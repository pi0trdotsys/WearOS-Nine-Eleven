package dev.rosinski.watchface.energybridge;

import android.content.ComponentName;
import android.util.Log;

import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;

import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.DataMapItem;
import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.WearableListenerService;

import java.nio.charset.StandardCharsets;

/**
 * Receives a score from the paired phone and asks Wear OS to redraw it.
 *
 * Two independent delivery paths are handled: {@link #onDataChanged} (the
 * DataClient / DataItem sync API - persists a value the system replicates to
 * every connected node) and {@link #onMessageReceived} (the MessageClient
 * API - a direct, non-persisted send to one specific node). Both go through
 * the same manifest registration (a single BIND_LISTENER service handles
 * both callback types), so trying both from the phone costs nothing extra
 * here and gives two independent chances at delivery on OEM combinations
 * where one of the two APIs turns out not to be bridged.
 */
public final class EnergyScoreDataListenerService extends WearableListenerService {
    static final String PATH = "/nine-eleven/energy-score";
    private static final String TAG = "EnergyBridgeWatch";

    @Override
    public void onDataChanged(DataEventBuffer events) {
        Log.d(TAG, "onDataChanged: " + events.getCount() + " event(s)");
        for (DataEvent event : events) {
            if (event.getType() != DataEvent.TYPE_CHANGED) {
                continue;
            }
            String path = event.getDataItem().getUri().getPath();
            if (!PATH.equals(path)) {
                Log.d(TAG, "onDataChanged: ignoring unrelated path " + path);
                continue;
            }
            int score = DataMapItem.fromDataItem(event.getDataItem()).getDataMap().getInt("score", -1);
            Log.d(TAG, "onDataChanged: score=" + score + " via DataClient");
            applyScore(score);
        }
    }

    @Override
    public void onMessageReceived(MessageEvent event) {
        Log.d(TAG, "onMessageReceived: path=" + event.getPath());
        if (!PATH.equals(event.getPath())) {
            return;
        }
        int score;
        try {
            score = Integer.parseInt(new String(event.getData(), StandardCharsets.UTF_8));
        } catch (NumberFormatException e) {
            Log.e(TAG, "onMessageReceived: could not parse score payload", e);
            return;
        }
        Log.d(TAG, "onMessageReceived: score=" + score + " via MessageClient");
        applyScore(score);
    }

    private void applyScore(int score) {
        EnergyScoreStore.save(this, score);
        ComplicationDataSourceUpdateRequester
                .create(this, new ComponentName(this, EnergyScoreComplicationService.class))
                .requestUpdateAll();
        Log.d(TAG, "applyScore: saved and requested a complication refresh");
    }
}
