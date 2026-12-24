<div align="center">

<img src="watchface/src/main/res/drawable-nodpi/preview.png" width="128" alt="">

# Nine Eleven

**A Wear OS watch face with a big 24-hour segment clock and a car silhouette in the color you pick.**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![CI](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/pi0trdotsys/WearOS-Nine-Eleven)](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest)
![Wear OS 5+](https://img.shields.io/badge/Wear%20OS-5%2B-3DDC84?logo=wearos&logoColor=white)
[![License](https://img.shields.io/github/license/pi0trdotsys/WearOS-Nine-Eleven)](LICENSE)

[**Download**](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest) · [Design notes](docs/design.md) · [Energy score](docs/energy-score.md) · [Report a problem](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/issues)

</div>

Nine Eleven shows the time, steps, temperature and battery on a near-black background with one accent color, so it is quick to read and easy on the battery. It is made for the Samsung Galaxy Watch Ultra and written in Watch Face Format v2: only XML and images, no code running on the watch.

The look comes from the mockups in [WearOS-Nine-Eleven-Mockups](https://github.com/pi0trdotsys/WearOS-Nine-Eleven-Mockups). The one deliberate change is the clock, which uses seven-segment digits.

## Screenshots

![The watch face with a Porsche in orange, a G-Wagon in blue and a Cybertruck in green, and the dimmed always-on mode](docs/readme_banner.png)

*Three cars in three of the nine color themes, and the always-on mode on the right. The pictures are drawn by the project's own script ([tools/gen_art.py](tools/gen_art.py)), not photographed on a watch. On the watch the battery icon is also colored by charge level.*

## Features

- **Large 24-hour clock.** Seven-segment digits you can read at a glance.
- **Living minute ring.** An arc fills up during the hour and a small mark circles once a minute.
- **Steps with a goal bar.** You see the number and how much of the daily goal is done.
- **Temperature from any source.** Samsung Weather by default. The field is a complication, so you can choose another provider.
- **Battery that warns by color.** Mint from 50%, amber from 15 to 49%, red below 15%, the same in every theme.
- **Three car silhouettes.** Porsche 911 GT3, Mercedes G-Wagon and Tesla Cybertruck, without any logos.
- **Nine color themes.** Eight plain accents and one gradient, *Sunset*, from orange to magenta.
- **Always-on mode.** Black background, the car as an outline, dimmed segments and a small battery reading.
- **Energy score field.** With an optional helper app you type in your Samsung Health score by tapping the field on the watch.

## Getting started

### Install

You need `adb` on a computer in the same Wi-Fi network as the watch.

1. Download `nine-eleven-watchface-v<version>.apk` from the [latest release](https://github.com/pi0trdotsys/WearOS-Nine-Eleven/releases/latest).
2. On the watch, turn on *Developer options* → *ADB debugging* → *Wireless debugging* and pair the computer (*Pair new device*, then `adb pair <watch-IP>:<pairing-port>`).
3. Connect and install:

   ```bash
   adb connect <watch-IP>:<port>
   adb install -r nine-eleven-watchface-v<version>.apk
   ```

4. Long-press the current watch face and pick **Nine Eleven**.

The wireless debugging port changes every time the screen goes off. If `adb connect` fails, read the current port on the *Wireless debugging* screen.

### Update

Install the newer APK with the same `adb install -r` command; your settings stay. If you switch between a released APK and one you built yourself, the signatures may differ, and then you have to uninstall the old one first.

### Build from source

You need JDK 21 and the Android SDK (API 36).

```bash
./gradlew :watchface:assembleDebug
adb install -r watchface/build/outputs/apk/debug/watchface-debug.apk
```

## Configuration

Long-press the watch face and choose **Customize**. The names on the watch are in Polish:

| Setting | What you choose |
|---|---|
| **Kolor** (color) | *Ember* (default), *Crimson*, *Bursztyn* (amber), *Kwas* (acid green), *Lód* (ice blue), *Magenta*, *Mięta* (mint), *Biel* (white) or the *Zachód* (Sunset) gradient |
| **Samochód** (car) | one of the three silhouettes, with a small preview |
| **Temperatura** (temperature) | the data provider. Samsung Weather should be set already; if not, pick it here |
| **Energy score** | *Energy score* from the helper app described below; pick it once by hand. Without the app, leave the field empty and it shows `--` |

## Energy score

Samsung Health does not share its Energy score with watch faces, and neither Watch Face Format nor the watch itself offers another way to read it. This repository therefore contains two optional helper apps:

- **`energy-bridge-watch`** adds an *Energy score* provider to the watch. Tap the ENERGIA field, set the number with the bezel, the crown or the − and + buttons, and the field and its bar show it. This works without a phone.
- **`energy-bridge-companion`** is a phone app that reads the score from Samsung Health and sends it to the watch. On the tested devices (Galaxy Watch Ultra with a Xiaomi/POCO phone) the data **does not reach the watch**, although the phone reports success. The APK attached to releases is built without Samsung's library, so it sends only a test value.

What was tested, the likely cause and how to build both apps: [docs/energy-score.md](docs/energy-score.md).

## Privacy

The watch face has no code of its own (`android:hasCode="false"`), so it cannot send anything. It only displays the steps, battery and complication data that the watch gives it. The optional phone app reads today's Energy score from Samsung Health after you agree and sends it only to the connected watch.

## Tech stack

- Watch Face Format v2 (declarative XML), Wear OS 5 or newer (`minSdk 34`, `targetSdk 36`)
- Gradle with the Kotlin DSL and three modules: `watchface`, `energy-bridge-watch` (Java), `energy-bridge-companion` (Kotlin and Java, Android 10+)
- Samsung Health Data SDK for the phone app; Samsung does not allow sharing the file, so it is not in the repository
- Python with NumPy and Pillow for the artwork

## Development

| Path | What is inside |
|---|---|
| `watchface/src/main/res/raw/watchface.xml` | the whole watch face |
| `tools/gen_art.py`, `tools/cars.py` | draw the background, the ring, the cars and the preview |
| `tools/gen_companion_icon.py` | draws the icon of the phone app |
| `energy-bridge-watch/`, `energy-bridge-companion/` | the optional Energy score apps |

After changing the artwork, run `python3 tools/gen_art.py` and build again. The layout, colors, artwork and the schema and memory checks are described in [docs/design.md](docs/design.md).

CI builds the watch face and `energy-bridge-watch`. It skips the phone app, because that one needs Samsung's file.

## Project status

Active. Checked on one watch, a Galaxy Watch Ultra with Android 16 and One UI 8 Watch, in normal and always-on mode. Known limits:

- Texts on the watch face and in its editor are only in Polish.
- The Energy score has to be typed in by hand, because the phone cannot deliver it to the watch.
- The watch helper app is not attached to releases, so you have to build it yourself.

## License

[MIT](LICENSE). The bundled fonts have their own license, SIL OFL 1.1 (texts in [`licenses/`](licenses)): [Saira Condensed](https://fonts.google.com/specimen/Saira+Condensed), [IBM Plex Mono](https://fonts.google.com/specimen/IBM+Plex+Mono) and [DSEG7 Classic](https://github.com/keshikan/DSEG).

Car names only describe the body shape and appear only in the editor, never on the watch face. The silhouettes contain no logo, emblem or name of any manufacturer.
