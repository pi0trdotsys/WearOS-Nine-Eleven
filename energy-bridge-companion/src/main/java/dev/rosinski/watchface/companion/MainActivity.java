package dev.rosinski.watchface.companion;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.wearable.MessageClient;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.PutDataMapRequest;
import com.google.android.gms.wearable.PutDataRequest;
import com.google.android.gms.wearable.Wearable;

import java.nio.charset.StandardCharsets;
import java.util.List;

public class MainActivity extends Activity {

    private static final String TAG = "EnergyBridgeCompanion";

    /** Must match EnergyScoreDataListenerService.PATH on the watch side,
     * or neither delivery path below ever matches on arrival. */
    private static final String PATH = "/nine-eleven/energy-score";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Explicit colors throughout: Theme.DeviceDefault's inherited text
        // color resolved to black-on-near-black on this device (MIUI), which
        // made the whole screen below the title look blank - button included
        // - so every earlier tap landed on nothing. Never rely on inherited
        // theme defaults for a screen this bare; state every color.
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(64, 64, 64, 64);
        layout.setBackgroundColor(Color.parseColor("#1a1f1a"));

        TextView statusText = new TextView(this);
        statusText.setText("Nine Eleven Energy Companion\nGotowy do synchronizacji.");
        statusText.setTextSize(18f);
        statusText.setTextColor(Color.WHITE);
        statusText.setPadding(0, 0, 0, 48);

        Button syncButton = new Button(this);
        syncButton.setText("Pobierz Energy Score i wyślij na zegarek");
        syncButton.setTextColor(Color.WHITE);
        syncButton.setBackgroundColor(Color.parseColor("#fb6d27"));
        syncButton.setOnClickListener(v -> syncEnergyScore(statusText));

        layout.addView(statusText);
        layout.addView(syncButton);
        setContentView(layout);
    }

    /**
     * Reads the real score from Samsung Health first; only falls back to
     * the fixed stub value if that read comes back empty (no .aar yet, no
     * Developer Mode toggle, permission refused, or genuinely nothing
     * recorded today - see SamsungEnergyScoreReader's own doc comment).
     * The status line always says which one actually happened, so a stub
     * value is never mistaken for a real reading.
     *
     * Once a number is in hand, it's sent through two independent Wearable
     * APIs at once: DataClient (persisted, replicated to every connected
     * node by the system - already confirmed to succeed against the right
     * node/path on this phone) and MessageClient (a direct send to one
     * specific currently-connected node). They are unrelated code paths
     * through Play Services, so trying both costs nothing and doubles the
     * chance of working on an OEM combination where one of the two isn't
     * bridged to third-party listener services.
     */
    private void syncEnergyScore(TextView statusTextView) {
        statusTextView.setText("Odczyt Energy Score z Samsung Health …");
        SamsungEnergyScoreReader.readLatest(this, score -> runOnUiThread(() -> {
            boolean real = score != null;
            int energyScore = real ? score : fetchEnergyScoreFromSamsungHealth();
            statusTextView.setText((real
                    ? "Odczytano prawdziwy Energy Score: "
                    : "Brak prawdziwego odczytu (zob. libs/README.md) - wysyłam wartość testową: ")
                    + energyScore + "\nWysyłanie …");
            sendViaDataClient(energyScore, statusTextView);
            sendViaMessageClient(energyScore, statusTextView);
        }));
    }

    private void sendViaDataClient(int energyScore, TextView statusTextView) {
        Log.d(TAG, "[DataClient] sending score=" + energyScore + " to path=" + PATH);

        PutDataMapRequest putDataMapReq = PutDataMapRequest.create(PATH);
        putDataMapReq.getDataMap().putInt("score", energyScore);
        putDataMapReq.getDataMap().putLong("timestamp", System.currentTimeMillis());

        PutDataRequest request = putDataMapReq.asPutDataRequest();
        request.setUrgent();

        Wearable.getDataClient(this).putDataItem(request)
            .addOnSuccessListener(dataItem -> {
                Log.d(TAG, "[DataClient] putDataItem succeeded: " + dataItem.getUri());
                appendStatus(statusTextView, "DataClient: wysłano (" + dataItem.getUri() + ")");
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "[DataClient] putDataItem failed", e);
                appendStatus(statusTextView, "DataClient: błąd - " + e.getLocalizedMessage());
            });
    }

    private void sendViaMessageClient(int energyScore, TextView statusTextView) {
        byte[] payload = String.valueOf(energyScore).getBytes(StandardCharsets.UTF_8);
        MessageClient messageClient = Wearable.getMessageClient(this);

        Wearable.getNodeClient(this).getConnectedNodes()
            .addOnSuccessListener(nodes -> {
                Log.d(TAG, "[MessageClient] connected nodes: " + nodes.size());
                if (nodes.isEmpty()) {
                    appendStatus(statusTextView, "MessageClient: brak połączonych węzłów");
                    return;
                }
                for (Node node : nodes) {
                    messageClient.sendMessage(node.getId(), PATH, payload)
                        .addOnSuccessListener(unused -> {
                            Log.d(TAG, "[MessageClient] sent to " + node.getDisplayName() + " (" + node.getId() + ")");
                            appendStatus(statusTextView, "MessageClient: wysłano do " + node.getDisplayName());
                            Toast.makeText(MainActivity.this, "Wysłano: " + energyScore, Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "[MessageClient] send to " + node.getId() + " failed", e);
                            appendStatus(statusTextView, "MessageClient: błąd do " + node.getDisplayName()
                                    + " - " + e.getLocalizedMessage());
                        });
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "[MessageClient] getConnectedNodes failed", e);
                appendStatus(statusTextView, "MessageClient: nie udało się odczytać węzłów - " + e.getLocalizedMessage());
            });
    }

    /** Both send paths report back asynchronously and independently, so
     * results accumulate as lines rather than overwriting each other. */
    private void appendStatus(TextView statusTextView, String line) {
        runOnUiThread(() -> statusTextView.setText(statusTextView.getText() + "\n" + line));
    }

    /**
     * Fallback only - {@link SamsungEnergyScoreReader} is the real path now.
     * This fires when that read comes back null: no .aar in libs/ yet, no
     * Developer Mode toggle, permission refused, or nothing recorded today.
     * Keeping a fixed number here still lets the watch-side plumbing
     * (DataClient/MessageClient send, EnergyScoreComplicationService,
     * the complication rendering itself) be exercised and demoed before
     * the real Samsung Health hookup is fully set up - the status line
     * always says explicitly which one actually happened, so this is never
     * mistaken for a real reading.
     */
    private int fetchEnergyScoreFromSamsungHealth() {
        return 85;
    }
}
