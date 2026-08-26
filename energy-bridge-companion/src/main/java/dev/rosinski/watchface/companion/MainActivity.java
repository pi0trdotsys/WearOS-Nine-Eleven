package dev.rosinski.watchface.companion;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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

    private static final int COL_BG = 0xFF0F1218;
    private static final int COL_CARD = 0xFF161B23;
    private static final int COL_ACCENT = 0xFFFB6D27;
    private static final int COL_INK = 0xFFF4F5F8;
    private static final int COL_MUTED = 0xFF9AA3AF;
    private static final int COL_ON_ACCENT = 0xFF08090F;

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Everything is sized in dp (not px) and lives inside a ScrollView, so
        // the whole screen keeps fitting regardless of density, font scaling
        // or how many status lines the async send callbacks append. Explicit
        // colors throughout: Theme.DeviceDefault's inherited text color
        // resolved to black-on-near-black on some devices (MIUI), which made
        // the screen look blank. Never rely on inherited theme defaults.
        float d = getResources().getDisplayMetrics().density;
        int pad = Math.round(20 * d);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(COL_BG);
        scroll.setFillViewport(true);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(pad, Math.round(28 * d), pad, Math.round(28 * d));
        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Nine Eleven\nEnergy Companion");
        title.setTextColor(COL_INK);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        column.addView(title, matchWidth());

        TextView subtitle = new TextView(this);
        subtitle.setText("Energy Score z Samsung Health na zegarek");
        subtitle.setTextColor(COL_MUTED);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = matchWidth();
        subLp.topMargin = Math.round(6 * d);
        column.addView(subtitle, subLp);

        statusText = new TextView(this);
        statusText.setText("Gotowy do synchronizacji.");
        statusText.setTextColor(COL_MUTED);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        statusText.setLineSpacing(0f, 1.25f);
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setColor(COL_CARD);
        statusBg.setCornerRadius(14 * d);
        statusText.setBackground(statusBg);
        int statusPad = Math.round(14 * d);
        statusText.setPadding(statusPad, statusPad, statusPad, statusPad);
        LinearLayout.LayoutParams statusLp = matchWidth();
        statusLp.topMargin = Math.round(20 * d);
        column.addView(statusText, statusLp);

        TextView sync = actionButton("Pobierz i wyślij na zegarek");
        sync.setOnClickListener(v -> syncEnergyScore());
        LinearLayout.LayoutParams syncLp = matchWidth();
        syncLp.topMargin = Math.round(20 * d);
        column.addView(sync, syncLp);

        setContentView(scroll);
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** A plain TextView styled as a button - avoids the platform Button's
     * backgroundTint overriding the accent color on Material/AppCompat themes. */
    private TextView actionButton(String label) {
        float d = getResources().getDisplayMetrics().density;
        TextView button = new TextView(this);
        button.setText(label);
        button.setAllCaps(true);
        button.setTextColor(COL_ON_ACCENT);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setLetterSpacing(0.02f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COL_ACCENT);
        bg.setCornerRadius(24 * d);
        button.setBackground(bg);
        int vPad = Math.round(14 * d);
        button.setPadding(0, vPad, 0, vPad);
        return button;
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
    private void syncEnergyScore() {
        setStatus("Odczyt Energy Score z Samsung Health …");
        SamsungEnergyScoreReader.readLatest(this, score -> runOnUiThread(() -> {
            boolean real = score != null;
            int energyScore = real ? score : fetchEnergyScoreFromSamsungHealth();
            setStatus((real
                    ? "Odczytano prawdziwy Energy Score: "
                    : "Brak prawdziwego odczytu (zob. libs/README.md) — wysyłam wartość testową: ")
                    + energyScore + "\nWysyłanie …");
            sendViaDataClient(energyScore);
            sendViaMessageClient(energyScore);
        }));
    }

    private void sendViaDataClient(int energyScore) {
        Log.d(TAG, "[DataClient] sending score=" + energyScore + " to path=" + PATH);

        PutDataMapRequest putDataMapReq = PutDataMapRequest.create(PATH);
        putDataMapReq.getDataMap().putInt("score", energyScore);
        putDataMapReq.getDataMap().putLong("timestamp", System.currentTimeMillis());

        PutDataRequest request = putDataMapReq.asPutDataRequest();
        request.setUrgent();

        Wearable.getDataClient(this).putDataItem(request)
            .addOnSuccessListener(dataItem -> {
                Log.d(TAG, "[DataClient] putDataItem succeeded: " + dataItem.getUri());
                appendStatus("DataClient: wysłano (" + dataItem.getUri() + ")");
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "[DataClient] putDataItem failed", e);
                appendStatus("DataClient: błąd — " + e.getLocalizedMessage());
            });
    }

    private void sendViaMessageClient(int energyScore) {
        byte[] payload = String.valueOf(energyScore).getBytes(StandardCharsets.UTF_8);
        MessageClient messageClient = Wearable.getMessageClient(this);

        Wearable.getNodeClient(this).getConnectedNodes()
            .addOnSuccessListener(nodes -> {
                Log.d(TAG, "[MessageClient] connected nodes: " + nodes.size());
                if (nodes.isEmpty()) {
                    appendStatus("MessageClient: brak połączonych węzłów");
                    return;
                }
                for (Node node : nodes) {
                    messageClient.sendMessage(node.getId(), PATH, payload)
                        .addOnSuccessListener(unused -> {
                            Log.d(TAG, "[MessageClient] sent to " + node.getDisplayName() + " (" + node.getId() + ")");
                            appendStatus("MessageClient: wysłano do " + node.getDisplayName());
                            Toast.makeText(MainActivity.this, "Wysłano: " + energyScore, Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "[MessageClient] send to " + node.getId() + " failed", e);
                            appendStatus("MessageClient: błąd do " + node.getDisplayName()
                                    + " — " + e.getLocalizedMessage());
                        });
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "[MessageClient] getConnectedNodes failed", e);
                appendStatus("MessageClient: nie udało się odczytać węzłów — " + e.getLocalizedMessage());
            });
    }

    private void setStatus(String text) {
        statusText.setText(text);
    }

    /** Both send paths report back asynchronously and independently, so
     * results accumulate as lines rather than overwriting each other. */
    private void appendStatus(String line) {
        runOnUiThread(() -> statusText.setText(statusText.getText() + "\n" + line));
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
