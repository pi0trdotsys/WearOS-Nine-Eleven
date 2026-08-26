package dev.rosinski.watchface.companion

import android.app.Activity
import android.util.Log
import com.samsung.android.sdk.health.data.HealthDataService
import com.samsung.android.sdk.health.data.permission.AccessType
import com.samsung.android.sdk.health.data.permission.Permission
import com.samsung.android.sdk.health.data.request.DataTypes
import com.samsung.android.sdk.health.data.request.LocalTimeFilter
import com.samsung.android.sdk.health.data.request.Ordering
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Java-friendly callback - a `fun interface` is a plain SAM interface from
 * Java's side, so MainActivity.java can pass a lambda. */
fun interface EnergyScoreCallback {
    /** Null when permission was refused or nothing is recorded for today. */
    fun onResult(score: Int?)
}

/**
 * Reads today's Energy Score from the Samsung Health Data SDK
 * (`com.samsung.android.sdk.health.data`), replacing the hardcoded stub
 * that used to live in MainActivity.
 *
 * This needs two things neither this file nor Gradle can supply on their
 * own - see energy-bridge-companion/libs/README.md:
 *   1. The SDK's `.aar`, downloaded from a Samsung Developer account and
 *      dropped into libs/ (Samsung doesn't publish it to Maven, and it
 *      isn't redistributable, so it can't be fetched or checked in here).
 *   2. "Developer Mode for Data Read" switched on inside the Samsung
 *      Health app on the phone that runs this - lets you read data
 *      without Samsung's partner-approval process.
 *
 * Confidence level, so a future debugging pass knows where to look first:
 *   - HealthDataService.getStore(), Permission.of(type, AccessType.READ),
 *     store.getGrantedPermissions/requestPermissions(), and the
 *     `DataTypes.X.readDataRequestBuilder.setLocalTimeFilter(...)
 *     .setOrdering(Ordering.DESC).build()` / `store.readData(request)
 *     .dataList` shape are copied close to verbatim from Samsung's own
 *     "Permission request" and "Read data" guide pages.
 *   - `DataTypes.ENERGY_SCORE` as the specific constant name follows the
 *     exact pattern shown for `DataTypes.HEART_RATE` / `DataTypes.STEPS`
 *     in those same verbatim examples, but wasn't itself shown verbatim.
 *   - The final field read, `latest[DataTypes.ENERGY_SCORE.energyScore]`,
 *     is the least certain line: EnergyScoreType's reference page names a
 *     value field "ENERGY_SCORE" but never shows the accessor syntax for
 *     it. If only one line is going to need fixing once real IDE
 *     autocomplete is available against the actual .aar, it's this one.
 */
object SamsungEnergyScoreReader {
    private const val TAG = "SamsungEnergyScoreReader"
    private val PERMISSIONS = setOf(Permission.of(DataTypes.ENERGY_SCORE, AccessType.READ))

    @JvmStatic
    fun readLatest(activity: Activity, callback: EnergyScoreCallback) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val store = HealthDataService.getStore(activity.applicationContext)

                var granted = store.getGrantedPermissions(PERMISSIONS)
                if (!granted.containsAll(PERMISSIONS)) {
                    Log.d(TAG, "requesting Energy Score read permission")
                    store.requestPermissions(PERMISSIONS, activity)
                    granted = store.getGrantedPermissions(PERMISSIONS)
                }
                if (!granted.containsAll(PERMISSIONS)) {
                    Log.w(TAG, "Energy Score permission not granted")
                    callback.onResult(null)
                    return@launch
                }

                val today = LocalDate.now()
                val readRequest = DataTypes.ENERGY_SCORE.readDataRequestBuilder
                    .setLocalTimeFilter(LocalTimeFilter.of(today.atStartOfDay(), today.plusDays(1).atStartOfDay()))
                    .setOrdering(Ordering.DESC)
                    .build()

                val points = store.readData(readRequest).dataList
                val latest = points.firstOrNull()
                if (latest == null) {
                    Log.d(TAG, "no Energy Score recorded for today yet")
                    callback.onResult(null)
                    return@launch
                }

                val score = latest[DataTypes.ENERGY_SCORE.energyScore]
                Log.d(TAG, "read score=$score")
                callback.onResult(score)
            } catch (e: Exception) {
                Log.e(TAG, "failed to read Energy Score", e)
                callback.onResult(null)
            }
        }
    }
}
