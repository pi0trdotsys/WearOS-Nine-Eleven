package dev.rosinski.watchface.energybridge;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.RemoteException;
import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationText;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.data.PlainComplicationText;
import androidx.wear.watchface.complications.data.RangedValueComplicationData;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/** Selectable watch-side provider. The phone bridge (or on-watch manual
 * entry) pushes score updates.
 *
 * Served as RANGED_VALUE (0..100) rather than plain SHORT_TEXT: the watch
 * face's 16-chip energy bar is already wired for any numeric complication
 * type (it reads RANGED_VALUE_VALUE/MIN/MAX to compute a fill fraction) but
 * stays hidden for SHORT_TEXT, which carries no such range - a plain string
 * gives it nothing to compute. [COMPLICATION.TEXT] is unaffected either way,
 * since it's set explicitly below, so the numeric label keeps rendering
 * exactly as it did before. */
public final class EnergyScoreComplicationService extends ComplicationDataSourceService {
    @Override
    public void onComplicationRequest(
            ComplicationRequest request,
            ComplicationRequestListener listener) {
        try {
            listener.onComplicationData(dataFor(EnergyScoreStore.read(this)));
        } catch (RemoteException ignored) {
            // The system cancelled the request before it could be delivered.
        }
    }

    @Override
    public ComplicationData getPreviewData(ComplicationType type) {
        return dataFor(84);
    }

    private ComplicationData dataFor(int score) {
        boolean valid = score >= 0 && score <= 100;
        // RangedValueComplicationData requires min <= value <= max, so an
        // unset score (-1, before the first manual entry) clamps to an empty
        // bar rather than being passed through - the "--" text still makes
        // clear no real value has been entered yet.
        float value = valid ? score : 0f;
        PlainComplicationText valueText =
                new PlainComplicationText.Builder(valid ? Integer.toString(score) : "--").build();
        ComplicationText contentDescription = new PlainComplicationText.Builder(
                "Energy score" + (valid ? " " + score : "")).build();
        // Tapping the ENERGIA field on the watch face opens the manual-entry
        // screen - the intended way to type the value in on-device.
        PendingIntent tapAction = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, EnergyScoreEntryActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new RangedValueComplicationData.Builder(value, 0f, 100f, contentDescription)
                .setText(valueText)
                .setTapAction(tapAction)
                .build();
    }
}
