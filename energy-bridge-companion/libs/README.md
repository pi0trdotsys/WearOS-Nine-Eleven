# Samsung Health Data SDK goes here

This module reads Energy Score through Samsung's own Health Data SDK, which
Samsung ships as a plain `.aar` file rather than a Maven artifact - it is not
redistributable, so it is `.gitignore`d and **not** part of this repo. You
have to fetch your own copy:

1. Sign in with a Samsung Developer account at
   <https://developer.samsung.com/health/data/overview.html> and download
   **Samsung Health Data SDK** (the page listed v1.1.0, ~1.78 MB, at the time
   this was written - grab whatever the current version is).
2. Drop the `.aar` file straight into this folder
   (`energy-bridge-companion/libs/`). The build already references
   `libs/*.aar` via a `fileTree` dependency in `build.gradle.kts` - nothing
   else to configure.
3. On the **phone** that will run `energy-bridge-companion`, open
   **Samsung Health → ⋮ → Settings → About Samsung Health**, tap the version
   line 10+ times to reveal **Developer mode (Samsung Health Data SDK)**,
   agree to the notice, then switch **Developer Mode for Data Read** on.
   This lets you read data without Samsung's partner-approval process -
   fine for personal use; only *distributing* the app or *writing* data
   needs an actual partnership.
4. Build and run. The app will prompt for a Samsung Health read-permission
   consent screen the first time `SamsungEnergyScoreReader` runs - accept it.

Without the `.aar` present, the build itself won't complain (an empty
`libs/` just contributes nothing to the `fileTree` dependency) - instead
`:energy-bridge-companion:compileDebugKotlin` fails on "unresolved
reference" against `com.samsung.android.sdk.health.data.*` in
`SamsungEnergyScoreReader.kt`. That's expected, not a bug, until you've done
the above.
