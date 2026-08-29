package dev.rosinski.watchface.companion;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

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

    // Same near-black ground as the watch face's own Scene background, plus
    // both accents used for its one deliberate two-tone gradient (ember,
    // the watch face's default theme, mixed with magenta, one of its other
    // 7) - everywhere else on the watch face a theme is a single flat
    // color; this app is the one place that blends two on purpose.
    private static final int COL_BG = 0xFF08090F;
    private static final int COL_CARD = 0xFF14161F;
    private static final int COL_EMBER = 0xFFFB6D27;
    private static final int COL_MAGENTA = 0xFFFF3D8B;
    private static final int COL_INK = 0xFFF4F5F8;
    private static final int COL_MUTED = 0xFF8E929A;
    private static final int COL_ON_ACCENT = 0xFF08090F;

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Edge-to-edge is enforced from API 35 regardless of what this app
        // asks for, and the previous layout never accounted for it: system
        // bars and the display cutout were drawn straight over the title
        // and the send button instead of insetting around them, which is
        // what "content doesn't fit" actually was here. Explicitly opting
        // in (rather than leaving it to vary by targetSdk) and padding the
        // root by the real system-bar/cutout insets makes it look the same
        // - correctly - on every API level from 29 up.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        // Everything is sized in dp (not px) and lives inside a ScrollView, so
        // the whole screen keeps fitting regardless of density, font scaling
        // or how many status lines the async send callbacks append. Explicit
        // colors throughout: Theme.DeviceDefault's inherited text color
        // resolved to black-on-near-black on some devices (MIUI), which made
        // the screen look blank. Never rely on inherited theme defaults.
        float d = getResources().getDisplayMetrics().density;
        int pad = Math.round(20 * d);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(COL_BG);
        // Two soft, off-center glows - the same radial-glow treatment as
        // the watch face's backdrop and this app's own launcher icon -
        // instead of one flat color, so the two apps read as one product.
        root.addView(glow(COL_EMBER, 340 * d), glowParams(-90 * d, -60 * d, Gravity.TOP | Gravity.START));
        root.addView(glow(COL_MAGENTA, 300 * d), glowParams(-80 * d, -40 * d, Gravity.BOTTOM | Gravity.END));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(pad, Math.round(28 * d), pad, Math.round(28 * d));
        scroll.addView(column, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Pad the scrollable content by the real system-bar/cutout insets on
        // top of its own fixed padding, rather than letting either the
        // status bar or the gesture nav bar draw over it.
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, 0, bars.right, 0);
            column.setPadding(pad, Math.round(28 * d) + bars.top, pad, Math.round(28 * d) + bars.bottom);
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("Nine Eleven\nEnergy Companion");
        title.setTextColor(COL_INK);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        column.addView(title, matchWidth());

        column.addView(gradientRule(), ruleParams(d));

        TextView subtitle = new TextView(this);
        subtitle.setText("ENERGY SCORE Z SAMSUNG HEALTH NA ZEGAREK");
        subtitle.setTextColor(COL_MUTED);
        subtitle.setTypeface(Typeface.MONOSPACE);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        subtitle.setLetterSpacing(0.12f);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = matchWidth();
        subLp.topMargin = Math.round(14 * d);
        column.addView(subtitle, subLp);

        statusText = new TextView(this);
        statusText.setText("Gotowy do synchronizacji.");
        statusText.setTextColor(COL_MUTED);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        statusText.setLineSpacing(0f, 1.25f);
        statusText.setBackground(gradientBorderCard(d));
        int statusPad = Math.round(15 * d);
        statusText.setPadding(statusPad, statusPad, statusPad, statusPad);
        LinearLayout.LayoutParams statusLp = matchWidth();
        statusLp.topMargin = Math.round(22 * d);
        column.addView(statusText, statusLp);

        TextView sync = actionButton("Pobierz i wyślij na zegarek");
        sync.setOnClickListener(v -> syncEnergyScore());
        LinearLayout.LayoutParams syncLp = matchWidth();
        syncLp.topMargin = Math.round(20 * d);
        column.addView(sync, syncLp);

        setContentView(root);
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** A soft, blurred-looking radial glow behind the content - approximated
     * with a RADIAL GradientDrawable fading to transparent, same trick as
     * tools/gen_art.py's own backdrop glow. */
    private View glow(int color, float diameter) {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientRadius(diameter / 2f);
        g.setColors(new int[]{
                withAlpha(color, 130), withAlpha(color, 40), withAlpha(color, 0)});
        v.setBackground(g);
        return v;
    }

    private FrameLayout.LayoutParams glowParams(float dx, float dy, int gravity) {
        int size = Math.round(680 * getResources().getDisplayMetrics().density / 2);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.gravity = gravity;
        lp.leftMargin = Math.round(dx);
        lp.topMargin = Math.round(dy);
        lp.rightMargin = Math.round(dx);
        lp.bottomMargin = Math.round(dy);
        return lp;
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** A thin ember -> magenta gradient hairline, echoing the watch face's
     * own hairline dividers but carrying this app's one two-color mix. */
    private View gradientRule() {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{withAlpha(COL_EMBER, 0), COL_EMBER, COL_MAGENTA, withAlpha(COL_MAGENTA, 0)});
        v.setBackground(g);
        return v;
    }

    private LinearLayout.LayoutParams ruleParams(float d) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(120 * d), Math.round(2 * d));
        lp.topMargin = Math.round(14 * d);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    /** Card with a thin gradient (rather than flat) border: an outer
     * gradient-filled rounded rect showing only as a 1.2dp ring around an
     * inset, solid-filled inner rect of the same radius. */
    private LayerDrawable gradientBorderCard(float d) {
        GradientDrawable border = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{withAlpha(COL_EMBER, 130), withAlpha(COL_MAGENTA, 130)});
        border.setCornerRadius(15 * d);

        GradientDrawable fill = new GradientDrawable();
        fill.setColor(COL_CARD);
        fill.setCornerRadius(13.5f * d);

        LayerDrawable layered = new LayerDrawable(new android.graphics.drawable.Drawable[]{border, fill});
        int inset = Math.round(1.2f * d);
        layered.setLayerInset(1, inset, inset, inset, inset);
        return layered;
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
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{COL_EMBER, COL_MAGENTA});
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
