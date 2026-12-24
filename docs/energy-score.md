# Energy score

🇬🇧 English · [🇵🇱 Polski](energy-score.pl.md)

Part of [Nine Eleven](../README.md). This page explains why the watch face cannot show the Samsung Health Energy score by itself, what the two helper apps do and what was tested.

## Why there is no built-in source

Watch Face Format has no system data source for the Energy score. The available health sources are exactly `STEP_COUNT`, `STEP_GOAL`, `STEP_PERCENT`, `HEART_RATE` and `HEART_RATE_Z` (file `xsd/2/common/attributes/sourceType.xsd` in [google/watchface](https://github.com/google/watchface)). The score could only come from a **complication** exposed by Samsung Health.

Checked on a Galaxy Watch Ultra with `dumpsys package com.samsung.android.wear.shealth`: Samsung Health registers complications for steps, SpO2, sleep, stress, heart rate, exercise and more, **but not for the Energy score**. No other package on the watch offers it either. This is not a bug in the watch face: the provider does not exist in this software.

The ENERGIA slot accepts `SHORT_TEXT`, `RANGED_VALUE`, `GOAL_PROGRESS` and `EMPTY`. If Samsung Health adds a provider one day, it will work without changes. Until then the field shows `--`, unless you install the helper app.

## The helper apps

- **`energy-bridge-watch`** (watch). `EnergyScoreComplicationService` registers a `RANGED_VALUE` provider (0–100). The numeric type matters: the 16-segment bar computes its fill only from numbers, so with plain text it would stay empty. `EnergyScoreDataListenerService` listens on the Wear OS Data Layer at `/nine-eleven/energy-score`, saves the value in `EnergyScoreStore` and asks the system to refresh the field.
- **Typing it in by hand.** `EnergyScoreEntryActivity`, in the same app, sets the value directly on the watch with the rotating bezel, the crown or the − and + buttons. It opens from the app list or by tapping the ENERGIA field.
- **`energy-bridge-companion`** (phone). One button reads the score from Samsung Health and sends it to the watch in two ways: `DataClient.putDataItem()` and `MessageClient.sendMessage()`.

The `energy` slot in `watchface.xml` names this provider in `DefaultProviderPolicy`. On the tested watch the automatic selection **did not work**, so you have to pick *Energy score* once in the editor. The entry itself follows the Watch Face Format specification.

## What works and what does not

Tested on 18 August 2026 with a Galaxy Watch Ultra and a Xiaomi/POCO phone:

| Step | Result |
|---|---|
| The provider is visible in the watch face editor and can be selected | works |
| Phone: `putDataItem()` succeeds, with the right node and path | works, confirmed in the log (`putDataItem succeeded: wear://<id>/nine-eleven/energy-score`) |
| Watch: `EnergyScoreDataListenerService.onDataChanged()` saves the value | **does not arrive**: the file `shared_prefs/energy_score.xml` is never created on the watch |

Three real bugs were fixed on the way:

1. The manifest of `energy-bridge-watch` had a `<data android:pathPrefix="...">` filter on the `BIND_LISTENER` action. The intent that binds the service never carries that address, so the filter blocked the service completely. Paths have to be filtered in code, in `onDataChanged`.
2. The phone sent to `/energy_score` while the watch listened on `/nine-eleven/energy-score`.
3. The phone app was invisible: black text on a black background, inherited from `Theme.DeviceDefault` on MIUI. Earlier taps missed the button because nobody could see it.

The data still did not reach the watch. Every attempt ended the same way: the phone reported success and the watch saw nothing.

| Attempt | Result |
|---|---|
| Installing *Wear OS by Google* next to Galaxy Wearable | the watch is visible (`getConnectedNodes()` returns "Galaxy Watch Ultra"), **no change in delivery** |
| `MessageClient.sendMessage()` as a second path next to `DataClient.putDataItem()` | the phone reports success to the right node, **no change in delivery** |
| Checking directly on the watch with `run-as` | `shared_prefs/energy_score.xml` is never created, so the service is never called, although the app process is alive and not frozen |

Two separate Google mechanisms failed in the same way despite confirmed success on the phone. This points to a limit in Samsung's closed bridge (the `StDataLayerListener` service in the watch logs handles only Samsung's own paths), not to something another API could work around.

## Reading the score on the watch

This is not possible either. `EnergyScoreType` exists only in the **Samsung Health Data SDK**, which [runs on the phone](https://developer.samsung.com/health/data/guide/introduction.html). **Health Services**, the separate watch API, gives live sensor data such as heart rate or steps during a workout, without a daily score. Google's Health Connect does not sync the Energy score: steps, sleep and heart rate are there, Samsung's own scores are not.

## Reading the score on the phone

`SamsungEnergyScoreReader.kt` reads `EnergyScoreType` through the Samsung Health Data SDK (`com.samsung.android.sdk.health.data`). When it gets no value, `MainActivity.java` sends the constant `85` as a test value, and the status line always says whether the number is real.

The SDK is not a Maven dependency. Samsung offers it as an `.aar` file for people with a Samsung Developer account and does not allow sharing it, so it is not in this repository. Where to get it, where to put it and how to turn on developer mode in Samsung Health: [energy-bridge-companion/libs/README.md](../energy-bridge-companion/libs/README.md).

Without that file `:energy-bridge-companion:compileDebugKotlin` stops with "Unresolved reference". That is expected. The code was compiled against temporary stand-ins with the same signatures. One line remains uncertain, the exact name of the field that holds the score in `HealthDataPoint`, and a comment in the code marks it.

Even a real reading on the phone **will not reach the watch**, because the problem described above is in the transfer, not in the source of the number.

The phone APK attached to release 1.0.2 was built without the SDK, so it always sends the test value.

## Build and install

Put the `.aar` file in `energy-bridge-companion/libs/` first, or build only the watch app.

```bash
./gradlew :energy-bridge-watch:assembleDebug :energy-bridge-companion:assembleDebug
adb -s <watch> install -r energy-bridge-watch/build/outputs/apk/debug/energy-bridge-watch-debug.apk
adb -s <phone> install -r energy-bridge-companion/build/outputs/apk/debug/energy-bridge-companion-debug.apk
```

The phone connects to `adb` the same way as the watch: *Developer options* → *Wireless debugging* → *Pair new device* → `adb pair`, then `adb connect` with the port from the main screen of that option.
