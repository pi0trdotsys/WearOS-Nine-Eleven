<p align="center">
  <img alt="Three watch-face variants and the always-on mode" src="docs/readme_banner.png" width="100%">
</p>

# Nine Eleven (WearOS-Nine-Eleven)

**Wear OS watch face with a 24 h seven-segment clock (Watch Face Format) · Tarcza Wear OS z 24-godzinnym zegarem 7-segmentowym (Watch Face Format)**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![CI](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/pi0trdotsys/WearOS-Nine-Eleven)](LICENSE)
<img alt="Watch Face Format" src="https://img.shields.io/badge/Watch%20Face%20Format-v2-8e929a?style=flat-square&labelColor=08090f">
<img alt="Wear OS" src="https://img.shields.io/badge/Wear%20OS-5%2B-fb6d27?style=flat-square&labelColor=08090f">
<img alt="Device" src="https://img.shields.io/badge/Galaxy%20Watch-Ultra-4fd1ff?style=flat-square&labelColor=08090f">

<p align="center"><sub>Three silhouettes × three of the eight accents, plus the always-on mode on the right — rendered directly from <code>tools/gen_art.py</code>, so the image matches pixel for pixel what the watch face actually draws.</sub></p>

A watch face for the **Samsung Galaxy Watch Ultra** (Wear OS 5+ / One UI 6 Watch+), built in **Watch Face Format v2** — declarative XML, zero code, small package, low battery use.

The look is carried over 1:1 from the approved TypeScript mockups ([WearOS-Nine-Eleven-Mockups](https://github.com/pi0trdotsys/WearOS-Nine-Eleven-Mockups), component `WatchFace.tsx`, "future tech minimalism"): near-black background, a single ember-coloured accent, hairline dividers, small, widely spaced capitals. The only deviation from the mockup — on explicit request — is the time in a seven-segment font (DSEG7) instead of the mockup's proportional Saira Condensed.

## Features

| Element | Source |
| --- | --- |
| Time, 24 h, seven-segment | `[HOUR_0_23_Z]` : `[MINUTE_Z]` |
| Minute ring + live progress arc | `<Arc>` + `Transform` on `[MINUTE]`/`[SECOND]` |
| Steps | `[STEP_COUNT]` |
| Temperature | configurable complication (Samsung Weather) |
| Battery (always in the accent colour, red < 15%) | `[BATTERY_PERCENT]` |
| **Energy score** | complication slot — see below |
| 3 car silhouettes | `ListConfiguration` |
| 8 accent colours + 1 gradient | `ColorConfiguration` |

- Always-on display (AOD) mode
- Optional `energy-bridge-watch` / `energy-bridge-companion` modules that provide an Energy score complication provider (transport status described below)

## Tech stack

- Watch Face Format v2 (declarative XML), Wear OS 5+, `minSdk 34` / `targetSdk 36` for the watch-side modules
- Gradle (Kotlin DSL) multi-module project: `watchface`, `energy-bridge-watch` (Java), `energy-bridge-companion` (Kotlin/Java, phone, `minSdk 29`)
- Samsung Health Data SDK (phone companion, `.aar` not included in the repo)
- Python tools (`tools/gen_art.py`, `tools/cars.py`, `tools/gen_companion_icon.py`) to render the art procedurally
- Fonts: Saira Condensed, IBM Plex Mono, DSEG7 Classic (SIL OFL 1.1)

## Getting started

Build and install the watch face (details in [Build and installation](#build-and-installation)):

```bash
./gradlew :watchface:assembleDebug
adb connect <watch-IP>:<port>
adb install -r watchface/build/outputs/apk/debug/watchface-debug.apk
```

Prebuilt APKs are attached to the [latest release](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest).

## Project status

Active

## License

MIT — see [LICENSE](LICENSE). Bundled fonts are licensed under SIL OFL 1.1, see `licenses/`.

---

## Cars

Three silhouettes inspired by recognisable body styles: **Porsche 911 GT3**, **Mercedes G-Wagon**, **Tesla Cybertruck**.

Model names are **descriptive and visible only in the watch-face editor** (the selection list, next to the silhouette thumbnail), never on the watch face itself — exactly the way the `CarSpec.name` contract in the mockup treats them. No graphic contains a logo, emblem or manufacturer's name — these are original illustrations built from the proportions characteristic of a given body style (wheelbase, roofline height, overhangs, ride height), not a trace of a photo or someone else's artwork.

Each car is one flat white silhouette + a thin detail line (e.g. window groove, side line, door pillar) + wheels drawn programmatically (rim, 8 spokes, hub) — one set of images tinted with `tintColor` serves all 8 colour themes.

---

## Energy score — an important caveat

Watch Face Format has **no** system data source for Samsung Health's Energy score. The available health sources are exactly `STEP_COUNT`, `STEP_GOAL`, `STEP_PERCENT`, `HEART_RATE`, `HEART_RATE_Z` (`tools/wff/xsd/2/common/attributes/sourceType.xsd`). Energy score can only be shown through a **complication** exposed by Samsung Health.

Checked directly on the Galaxy Watch Ultra (`dumpsys package com.samsung.android.wear.shealth`): Samsung Health registers complications for steps, SpO2, sleep, stress, heart rate, exercise etc. — **but not for Energy score**. No package in the system exposes such a provider. This is not a bug in this watch face — the provider physically does not exist on this software.

The `ENERGIA` slot supports `SHORT_TEXT`, `RANGED_VALUE`, `GOAL_PROGRESS` and `EMPTY`, so if Samsung Health ever starts offering it, it will work unchanged. Until then the field shows `--`, unless the bridge below is installed and configured.

### `energy-bridge-watch` / `energy-bridge-companion` — a custom provider

Because the provider does not exist, these two modules **build** it:

* **`energy-bridge-watch`** (on the watch) — `EnergyScoreComplicationService` registers in the system as a `RANGED_VALUE` (0–100) complication provider, not a plain `SHORT_TEXT` — so the 16-segment bar under ENERGIA, which computes its fill only from numeric types, actually lights up instead of staying empty (the number in the middle of the field still comes from the same explicitly set text, so it looks identical to before). `EnergyScoreDataListenerService` listens on the Wear OS Data Layer at the path `/nine-eleven/energy-score`, stores the value in `EnergyScoreStore` and asks the system to refresh the complication.
* **`energy-bridge-companion`** (on the phone) — one button that sends the value via `Wearable.getDataClient().putDataItem(...)`.
* **manual entry** — `EnergyScoreEntryActivity` (in `energy-bridge-watch`) sets the value directly on the watch (rotating bezel/crown or −/+); it opens from the app drawer or by tapping the ENERGIA field on the watch face.

The `energy` slot in `watchface.xml` has a `DefaultProviderPolicy` pointing at this provider as the default — on the tested Galaxy Watch Ultra the automatic selection **did not work** (you have to pick "Energy Score" manually once in the editor; the code itself is correct and conforms to the WFF specification).

**State verified live (18 August 2026, Galaxy Watch Ultra + Xiaomi/POCO phone):**

| Stage | Status |
| --- | --- |
| Provider visible and selectable in the watch-face editor | ✅ confirmed |
| Phone → `putDataItem()` → success, correct node, correct path | ✅ confirmed by log (`putDataItem succeeded: wear://<id>/nine-eleven/energy-score`) |
| Watch → `EnergyScoreDataListenerService.onDataChanged()` → write to `EnergyScoreStore` | ❌ **does not arrive** — the file `shared_prefs/energy_score.xml` is never created on the watch |

Three real bugs were fixed along the way:

1. `energy-bridge-watch/.../AndroidManifest.xml` — a `<data android:pathPrefix="...">` filter on the `intent-filter` with the `BIND_LISTENER` action. The *binding* intent never carries this URI, so such a filter blocked binding the service altogether. Path filtering belongs in the code (`onDataChanged`), not in the manifest.
2. `energy-bridge-companion` sent to `/energy_score`, `energy-bridge-watch` waited on `/nine-eleven/energy-score` — different paths, zero chance of a match.
3. The UI in `energy-bridge-companion` was invisible (black text on a black background, inherited from `Theme.DeviceDefault` on this MIUI) — every earlier tap hit empty space because the button simply could not be seen.

Despite these fixes the data **did not reach** the watch — three independent attempts at the phone→watch transport, all with the same result (the phone reports success, the watch sees nothing):

| Attempt | Result |
| --- | --- |
| A. Installing "Wear OS by Google" alongside Galaxy Wearable | Installed, watch node visible (`getConnectedNodes()` returns "Galaxy Watch Ultra") — **no change in delivery** |
| B. `MessageClient.sendMessage()` as a second, independent path next to `DataClient.putDataItem()` | The phone reports success to the correct node (`[MessageClient] sent to Galaxy Watch Ultra`) — **no change in delivery** |
| Direct verification (`run-as` on the watch) | `shared_prefs/energy_score.xml` is never created — confirmed that `EnergyScoreDataListenerService` is never invoked, even though the app process is alive and not frozen |

Two different, independent Google implementations (DataClient and MessageClient) failed identically despite confirmed success on the phone side — this points to a limitation in Samsung's closed bridge (the `StDataLayerListener` service visible in the watch logs, which handles only Samsung's own internal paths), not to something that can be worked around with yet another API.

### D. Reading locally on the watch — checked, does not exist

I investigated whether Energy Score can be read directly on the watch, to bypass the phone↔watch bridge altogether. Source: [developer.samsung.com/health/data](https://developer.samsung.com/health/data/guide/introduction.html).

**It cannot.** `EnergyScoreType` exists and is documented, but only in the **Samsung Health Data SDK running on the phone** ("available on all Samsung smartphones and non-Samsung Android smartphones" — not a word about Wear OS). The separate watch API, **Health Services**, supports only live sensor data (heart rate, steps during a workout) — it has no composed daily score of its own. This is consistent with Energy Score being Samsung's own algorithm, not a raw sensor reading. I also checked Health Connect (Google) as an alternative — Energy Score is not among the synced types (steps, sleep, heart rate yes; Samsung's own scores, no).

### A real reading on the phone — wired up, needs your step

Since the phone cannot be bypassed, I wired up a real source instead of the stub `85`: **`SamsungEnergyScoreReader.kt`** reads `EnergyScoreType` through the Samsung Health Data SDK (`com.samsung.android.sdk.health.data`) and replaces the old constant value in `MainActivity.java` — the status bar always says outright whether the value read is real or a fallback.

This requires one manual step that I cannot do for you: the SDK is not a Maven dependency — Samsung distributes it as an `.aar` file to download from a Samsung Developer account, non-redistributable, so it is not in this repo (`.gitignore`). Full instructions (account, download, where to put the file, enabling developer mode in Samsung Health) are in **[energy-bridge-companion/libs/README.md](energy-bridge-companion/libs/README.md)**.

Without that file `:energy-bridge-companion:compileDebugKotlin` fails with "Unresolved reference" (checked) — this is expected, not a bug. I verified the logic itself (Kotlin/Java interop, query construction, callback) by compiling it against temporary stubs with identical signatures — it compiles cleanly; one line remains uncertain (the exact name of the accessor for the score value in `HealthDataPoint`), marked with a comment in the code.

**Even after real data is wired up on the phone, it will still not reach the watch** — the problem described above (A/B) is in the transport, not in the data source. These are two separate things: where the number comes from, and whether it gets to the watch.

## Temperature

Unlike Energy score, the provider **exists**: `com.samsung.android.watch.weather` registers the `WeatherComplicationService` complication (`SHORT_TEXT`/`LONG_TEXT`) and separate ones for feels-like temperature, UV and precipitation. The `TEMP` field is a complication slot with the same types — tap it in the editor and pick a provider. (An earlier version read `[WEATHER.TEMPERATURE]` hard-coded; that worked badly because it depended on the Weather app's location permission and, above all, there was nothing to choose in the editor — a source instead of a slot.)

---

## Configuration on the watch

Long-press the watch face → **Customize**:

* **Colour** — 8 flat accents (default *Ember*, `#FB6D27`, as in the mockup) + **Zachód (Sunset)** — the only gradient option (Ember → Magenta).
* **Car** — the 3 bodies listed above (with a thumbnail preview).
* **Complication** → `TEMP` — tap, pick a provider (Samsung Weather should attach by itself by default; if not, pick it manually).
* **Complication** → `ENERGIA` — tap, pick "Energy Score" **only if** you installed `energy-bridge-watch` (see above). Without it there is nothing sensible to choose from in the list and the field stays `--`.

---

## Gradient (Zachód / Sunset)

WFF v2 has native gradients (`LinearGradient`/`SweepGradient`, inside `Stroke`/`Fill`) — no extra PNG per theme is needed. Each colour option carries **two** entries in `colors` (for the 8 flat themes this is just a duplicate of the same hex — `[CONFIGURATION.theme.0]` and `.1` are then identical, so the gradient degenerates to a flat colour by itself), and *Zachód* (Sunset) is the only one with two different shades there. Covered by the gradient: the minute ring (`SweepGradient` spread over the whole face 0–360°, the second hand moves only along it), the Energy Score bar and the step-goal bar (`LinearGradient` on `Fill`), the second hand, and the car silhouette — the latter without any new rasters: the white car PNG (the same as always) serves as a `renderMode="MASK"` through which a gradient rectangle drawn underneath shows.

## Battery — colour signalling

The battery icon does not follow the theme — it signals the **charge level** regardless of the selected colour, so that it reads the same in each of the 9 themes: **mint ≥50%**, **amber 15–49%**, **red <15%** (the same `<Condition>`/`<Compare>`/`<Default>`, now with two thresholds instead of one).

---

## AOD

Black background, the car as an outline in the accent colour (no spokes, just a circle on the wheel), the clock above a dimmed `88:88` segment field, a small battery readout under the clock, only the main ring ticks — measured footprint: 2.6 MB.

---

## Build and installation

```bash
./gradlew :watchface:assembleDebug
```

```bash
adb connect <watch-IP>:<port>
```

```bash
adb install -r watchface/build/outputs/apk/debug/watchface-debug.apk
```

The APK is ~557 kB. On the watch, enable *Developer options* → *ADB debugging* → *Wireless debugging* beforehand. The wireless debugging port changes after each screen timeout — if `adb connect` does not connect, scan for the device again or read the port on the *Wireless debugging* screen.

### Optional: the Energy Score bridge

Two additional modules — one for the watch, one for the phone (see the "Energy score" section above for their current, only partially verified state — the phone→watch transport does not work on the tested hardware, regardless of where the phone gets the number).

`energy-bridge-companion` requires the Samsung Health Data SDK `.aar` file, which is not in this repo — see **[energy-bridge-companion/libs/README.md](energy-bridge-companion/libs/README.md)** before trying to build it, otherwise you will get a Kotlin compile error (expected, described there).

```bash
./gradlew :energy-bridge-watch:assembleDebug :energy-bridge-companion:assembleDebug
```

```bash
adb -s <watch> install -r energy-bridge-watch/build/outputs/apk/debug/energy-bridge-watch-debug.apk
adb -s <phone> install -r energy-bridge-companion/build/outputs/apk/debug/energy-bridge-companion-debug.apk
```

The phone connects to adb the same way as the watch: *Developer options* → *Wireless debugging* → *Pair new device* → `adb pair`, then `adb connect` on the port from the main screen of that option.

---

## Verification

Both tools come from the [`google/watchface`](https://github.com/google/watchface) repo:

```bash
java -jar tools/wff/wff-validator.jar 2 watchface/src/main/res/raw/watchface.xml
```

```bash
java -jar tools/wff/memory-footprint.jar --watch-face watchface/build/outputs/apk/debug/watchface-debug.apk --ambient-limit-mb 10 --active-limit-mb 100
```

State: schema validation **PASS**, memory budget **PASS** (2.2 MB active, 2.6 MB ambient), verified live on the Galaxy Watch Ultra (SM-L705F, Android 16 / One UI 8 Watch) in both modes.

---

## Artwork

Nothing is a photo or a trace of someone else's artwork — everything is drawn procedurally:

```bash
python3 tools/gen_art.py
```

**[tools/cars.py](tools/cars.py)** — profiles of the three bodies. Each car is a `top_spec` (roof/hood/nose/rear, from one wheel to the other) + `sill` (sill height) + the radius of each wheel. `body()` builds the full, closed silhouette itself, cutting a wheel-arch curve at each wheel so that the tyre always sits in the right cut-out — the first version skipped this and the wheels "detached" from the body.

**[tools/gen_art.py](tools/gen_art.py)** — rasterisation (4× oversampling, Lanczos): the palette (sampled from the mockup's actually rendered oklch tokens via a canvas in the browser, because WFF accepts only hex), the minute ring with 00/15/30/45 ticks, the background with a glow, the 16-segment energy-bar mask, the preview.

The illustrations are original and **contain no** logo, emblem, name or marks of any manufacturer.

**[tools/gen_companion_icon.py](tools/gen_companion_icon.py)** — the `energy-bridge-companion` icon: a fragment of the watch face itself (a gradient arc ember → magenta, a dot like the second hand, three chips like the energy bar) on the same near-black background. The only place in the project where two accents are mixed at once — everywhere else the theme has exactly one colour at a time.

```bash
python3 tools/gen_companion_icon.py
```

### Tuning

```python
CAR_BOX = (80, 148, 320, 96)    # x, y, w, h in 480x480 space
ENERGY_LABEL_Y = 58
ENERGY_VALUE_Y = 74
ENERGY_BAR_Y = 126
DIVIDER_Y = 252
METRIC_LABEL_Y = 258
METRIC_VALUE_Y = 274
STEPS_BAR_Y = 314
TIME_TOP = 340
```

After changing: `python3 tools/gen_art.py`, then `./gradlew :watchface:assembleDebug`.

---

## Layout

Design space 480×480 — the Ultra's native resolution, identical to the coordinate space in `WatchFace.tsx`.

```
 y  58..138   energy score (tapping opens manual entry)
 y 148..244   car
 y 252        line
 y 258..320   STEPS (goal bar) | TEMP | BATTERY (iPhone icon)
 y 340..432   24 h time
```

## Fonts

* [Saira Condensed](https://fonts.google.com/specimen/Saira+Condensed) — SIL OFL 1.1
* [IBM Plex Mono](https://fonts.google.com/specimen/IBM+Plex+Mono) — SIL OFL 1.1
* [DSEG7 Classic](https://github.com/keshikan/DSEG) — SIL OFL 1.1

Licences in `licenses/`.
