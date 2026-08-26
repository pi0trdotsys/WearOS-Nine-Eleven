package dev.rosinski.watchface.energybridge;

import android.app.Activity;
import android.content.ComponentName;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;

/**
 * Dial in the Energy Score by hand.
 *
 * This exists because the value genuinely cannot be fetched on the watch:
 * Watch Face Format exposes no energy-score data source, Samsung Health
 * registers no complication provider for it, its Data SDK is phone-only,
 * and pushing a value over from the phone does not survive Samsung's data
 * layer bridge (see the repo README). Typing it in is the one path that
 * works entirely on-device.
 *
 * Reached either from the launcher or - the intended route - by tapping the
 * ENERGIA field on the watch face itself, which
 * {@link EnergyScoreComplicationService} wires up as the complication's tap
 * action.
 *
 * Input is deliberately redundant: the rotating bezel / crown for speed
 * (a hundred single taps to get from 0 to 84 would be absurd), plus -/+
 * with press-and-hold repeat for anything without a rotary input.
 */
public final class EnergyScoreEntryActivity extends Activity {

    private static final int MIN = 0;
    private static final int MAX = 100;
    private static final int DEFAULT = 50;

    private static final int COL_BG = 0xFF08090F;
    private static final int COL_ACCENT = 0xFFFB6D27;
    private static final int COL_INK = 0xFFF4F5F8;
    private static final int COL_MUTED = 0xFF8E929A;

    /** Hold-to-repeat: first repeat after this, then every REPEAT_MS. */
    private static final long HOLD_DELAY_MS = 400L;
    private static final long REPEAT_MS = 60L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private int score;
    private TextView valueView;
    private View root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int stored = EnergyScoreStore.read(this);
        score = (stored < MIN || stored > MAX) ? DEFAULT : stored;

        setContentView(buildUi());
        render();
    }

    // ---------------------------------------------------------------- ui --
    private View buildUi() {
        float density = getResources().getDisplayMetrics().density;
        int screenW = getResources().getDisplayMetrics().widthPixels;

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        column.setBackgroundColor(COL_BG);
        // Round display: keep everything well inside the inscribed square so
        // nothing is clipped by the curve. 0.16 of the width each side leaves
        // a comfortable margin at the widest point.
        int sidePad = Math.round(screenW * 0.16f);
        column.setPadding(sidePad, 0, sidePad, 0);
        // Rotary events only arrive at a focused view.
        column.setFocusable(true);
        column.setFocusableInTouchMode(true);

        TextView label = new TextView(this);
        label.setText(R.string.energy_score_label);
        label.setAllCaps(true);
        label.setTextColor(COL_MUTED);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        label.setLetterSpacing(0.3f);
        label.setGravity(Gravity.CENTER);
        column.addView(label, matchWidth());

        valueView = new TextView(this);
        valueView.setTextColor(COL_ACCENT);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 56f);
        valueView.setGravity(Gravity.CENTER);
        valueView.setIncludeFontPadding(false);
        column.addView(valueView, matchWidth());

        LinearLayout steppers = new LinearLayout(this);
        steppers.setOrientation(LinearLayout.HORIZONTAL);
        steppers.setGravity(Gravity.CENTER);
        int stepSize = Math.round(52 * density);
        int stepGap = Math.round(14 * density);

        View minus = stepButton("−", -1, stepSize);
        View plus = stepButton("+", +1, stepSize);
        LinearLayout.LayoutParams stepLp =
                new LinearLayout.LayoutParams(stepSize, stepSize);
        stepLp.setMargins(stepGap, Math.round(6 * density), stepGap, 0);
        steppers.addView(minus, stepLp);
        steppers.addView(plus, new LinearLayout.LayoutParams(stepLp));
        column.addView(steppers, matchWidth());

        TextView save = new TextView(this);
        save.setText(R.string.save);
        save.setAllCaps(true);
        save.setTextColor(COL_BG);
        save.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        save.setLetterSpacing(0.14f);
        save.setGravity(Gravity.CENTER);
        GradientDrawable saveBg = new GradientDrawable();
        saveBg.setColor(COL_ACCENT);
        saveBg.setCornerRadius(22 * density);
        save.setBackground(saveBg);
        int savePadV = Math.round(9 * density);
        save.setPadding(0, savePadV, 0, savePadV);
        save.setOnClickListener(v -> commit());
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveLp.topMargin = Math.round(16 * density);
        column.addView(save, saveLp);

        root = column;
        return column;
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private View stepButton(String glyph, int delta, int size) {
        TextView button = new TextView(this);
        button.setText(glyph);
        button.setTextColor(COL_INK);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        button.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xFF1B1F27);
        bg.setStroke(Math.round(getResources().getDisplayMetrics().density), 0x33FFFFFF);
        button.setBackground(bg);
        button.setClickable(true);

        // Tap steps by one; holding repeats, so reaching a far value stays
        // quick even without a rotary input.
        Runnable[] repeat = new Runnable[1];
        repeat[0] = () -> {
            if (nudge(delta, button)) {
                handler.postDelayed(repeat[0], REPEAT_MS);
            }
        };
        button.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPressed(true);
                    nudge(delta, v);
                    handler.postDelayed(repeat[0], HOLD_DELAY_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setPressed(false);
                    handler.removeCallbacks(repeat[0]);
                    return true;
                default:
                    return false;
            }
        });
        return button;
    }

    // ------------------------------------------------------------- input --
    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
            float scroll = event.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (scroll != 0f) {
                nudge(scroll > 0 ? 1 : -1, root);
            }
            return true;
        }
        return super.onGenericMotionEvent(event);
    }

    /** @return true when the value actually moved, so hold-repeat can stop
     *  itself at the ends instead of buzzing forever. */
    private boolean nudge(int delta, View feedbackOn) {
        int next = Math.max(MIN, Math.min(MAX, score + delta));
        if (next == score) {
            return false;
        }
        score = next;
        render();
        if (feedbackOn != null) {
            feedbackOn.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        return true;
    }

    private void render() {
        valueView.setText(String.valueOf(score));
    }

    private void commit() {
        EnergyScoreStore.save(this, score);
        ComplicationDataSourceUpdateRequester
                .create(this, new ComponentName(this, EnergyScoreComplicationService.class))
                .requestUpdateAll();
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (root != null) {
            root.requestFocus();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacksAndMessages(null);
    }
}
