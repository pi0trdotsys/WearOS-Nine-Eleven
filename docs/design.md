# Design and artwork

🇬🇧 English · [🇵🇱 Polski](design.pl.md)

Part of [Nine Eleven](../README.md). How the watch face is laid out, where its colors and pictures come from and how to check a change.

## Where the look comes from

The design follows the `WatchFace.tsx` component from [WearOS-Nine-Eleven-Mockups](https://github.com/pi0trdotsys/WearOS-Nine-Eleven-Mockups): near-black background, one accent color, hairline dividers and small, widely spaced capitals. The only planned difference is the clock, set in the seven-segment DSEG7 font instead of Saira Condensed.

## Layout

The design space is 480×480, the native resolution of the Galaxy Watch Ultra and the same coordinates as in `WatchFace.tsx`.

```
 y  58..138   energy score (tap to type it in)
 y 148..244   car
 y 252        line
 y 258..320   KROKI (steps, goal bar) | TEMP | BATERIA (battery, iPhone-style icon)
 y 340..432   24-hour clock
```

## Data sources

| Element | Source in Watch Face Format |
|---|---|
| Clock | `[HOUR_0_23_Z]` : `[MINUTE_Z]` |
| Minute ring with a moving arc | `<Arc>` with a `Transform` on `[MINUTE]` and `[SECOND]` |
| Seconds mark | `[SECOND] * 6` degrees, hidden in always-on mode |
| Steps and goal bar | `[STEP_COUNT]`, `[STEP_GOAL]` |
| Temperature | complication slot, Samsung Weather by default |
| Battery | `[BATTERY_PERCENT]` |
| Energy score | complication slot, see [energy-score.md](energy-score.md) |
| Cars | `ListConfiguration` |
| Colors | `ColorConfiguration` |

**Temperature** is a complication slot on purpose. The Samsung Weather app (`com.samsung.android.watch.weather`) offers `WeatherComplicationService` (`SHORT_TEXT` and `LONG_TEXT`) and separate providers for the feels-like temperature, UV and rain. An earlier version read `[WEATHER.TEMPERATURE]` directly. That depended on the location permission of the Weather app and gave nothing to choose in the editor.

## Colors

Each color option has **two** entries in `colors`. In the eight plain themes both are the same, so every gradient turns into a flat color by itself. *Zachód* (Sunset) is the only theme with two different shades (Ember to Magenta).

Watch Face Format v2 draws gradients natively (`LinearGradient` and `SweepGradient` inside `Stroke` or `Fill`), so no theme needs extra images. The gradient covers:

- the minute ring, as one `SweepGradient` around the whole face; the seconds mark only moves along it,
- the Energy score bar and the step goal bar,
- the car: the same white PNG works as a mask (`renderMode="MASK"`) over a gradient rectangle.

**The battery icon** ignores the theme. It always shows the charge level: mint from 50%, amber from 15 to 49%, red below 15%.

## Always-on mode

Black background, the car as an outline in the accent color with plain circles for wheels, the clock over a dimmed `88:88`, a small battery reading under the clock and only the main marks on the ring. Measured memory use: 2.6 MB.

## Cars

The three silhouettes are based on well-known body shapes: Porsche 911 GT3, Mercedes G-Wagon and Tesla Cybertruck. The outlines were traced from the reference sketches kept in [`tmp/`](../tmp) and are described as points in [tools/cars.py](../tools/cars.py). They contain no logo, emblem or name of any manufacturer. Model names only describe the shape and are visible only in the watch face editor, next to the thumbnail, never on the watch face.

Each car is one flat white silhouette, a thin detail line (for example a window or a door pillar) and wheels drawn by code: rim, eight spokes and hub. One set of white images serves every theme, because the color comes from the rectangle drawn under it (see [Colors](#colors)).

## Generating the artwork

All images on the watch face are drawn by Python scripts (NumPy and Pillow):

```bash
python3 tools/gen_art.py             # all watch face images and the preview
python3 tools/gen_companion_icon.py  # icon of the phone app
```

- **[tools/cars.py](../tools/cars.py)** holds the car profiles. A car is a `top_spec` (roof, hood, nose and rear, from one wheel to the other), a `sill` (height of the lower edge) and the radius of each wheel. `body()` closes the outline and cuts a wheel arch at each wheel, so the tire always sits in its place.
- **[tools/gen_art.py](../tools/gen_art.py)** draws the images at four times the size and scales them down (Lanczos): the ring with marks at 00, 15, 30 and 45, the background with a glow, the mask of the 16-segment bar and the preview. The palette was sampled from the mockup in a browser, because Watch Face Format accepts only hex colors and the mockup uses oklch.
- **[tools/gen_companion_icon.py](../tools/gen_companion_icon.py)** draws the phone app icon: a gradient arc, a dot like the seconds mark and three chips like the energy bar.

### Moving things around

The positions are constants in `tools/gen_art.py`, in the 480×480 space. Keep them in line with `watchface.xml`:

```python
CAR_BOX = (80, 148, 320, 96)    # x, y, w, h
ENERGY_LABEL_Y = 58
ENERGY_VALUE_Y = 74
ENERGY_BAR_Y = 126
DIVIDER_Y = 252
METRIC_LABEL_Y = 258
METRIC_VALUE_Y = 274
STEPS_BAR_Y = 314
TIME_TOP = 340
```

Then run `python3 tools/gen_art.py` and `./gradlew :watchface:assembleDebug`.

## Checking a change

Both tools come from [google/watchface](https://github.com/google/watchface). Put the `.jar` files in `tools/wff/`, where git ignores them.

```bash
# the XML follows the Watch Face Format v2 schema
java -jar tools/wff/wff-validator.jar 2 watchface/src/main/res/raw/watchface.xml

# memory use in both modes
java -jar tools/wff/memory-footprint.jar --watch-face watchface/build/outputs/apk/debug/watchface-debug.apk --ambient-limit-mb 10 --active-limit-mb 100
```

Last results: schema **PASS**, memory **PASS** (2.2 MB in normal mode, 2.6 MB in always-on mode). The watch face was also checked on a Galaxy Watch Ultra (SM-L705F, Android 16, One UI 8 Watch) in both modes.
