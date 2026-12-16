# cynexc Lounge — Android TV launcher

A cynexc-branded home-screen launcher for Android TV / Google TV, styled after the
[Lounge](https://github.com/Gingerbreadfork/lounge) launcher. The UI is a WebView
hosting `app/src/main/assets/index.html`; a small `Launcher` bridge lets the page
list and open the real apps installed on the device.

> **Why no prebuilt APK?** It was generated in an environment without the Android
> SDK and without network access to Google's Maven, so it couldn't be compiled
> there. Build it yourself in one step below — you need the SDK + internet, which
> Android Studio provides.

## Build

This project ships **without** the Gradle wrapper **jar** (a binary that couldn't
be fetched in the environment that generated the project). None of the paths below
need it — Android Studio and the CI workflow each provide Gradle themselves.

### Option A — Android Studio (easiest on a PC)
1. **File → Open** and select this folder (`cynexc-lounge-launcher`).
2. On first sync, Android Studio provisions Gradle 8.7 itself (and regenerates the
   wrapper) and downloads AGP 8.5.2, Kotlin 1.9.24 and SDK 34. If it prompts about
   a missing wrapper, let it use the project's `gradle-wrapper.properties`.
3. **Build → Build Bundle(s)/APK(s) → Build APK(s)**.
4. The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

### Option B — let GitHub build it (no local Android setup)
A workflow at `.github/workflows/android.yml` is included. Push this project to a
GitHub repo and GitHub Actions compiles the APK on its own runners:
- every push → the APK is uploaded as the **cynexc-lounge-debug** artifact
  (Actions tab → the run → Artifacts);
- push a tag like `v1.0` → the APK is also attached to a GitHub Release.

```bash
cd cynexc-lounge-launcher
git init && git add . && git commit -m "cynexc Lounge launcher"
git branch -M main
git remote add origin git@github.com:MasterIchi/cynexc-lounge-launcher.git
git push -u origin main
```

### Option C — command line (local)
```bash
cd cynexc-lounge-launcher
gradle wrapper --gradle-version 8.7     # one-time: creates ./gradlew + the jar
./gradlew assembleDebug                 # -> app/build/outputs/apk/debug/app-debug.apk
```
Requires JDK 17 and `ANDROID_HOME`/`ANDROID_SDK_ROOT` pointing at an Android SDK
with platform 34 + build-tools installed. (If you have a system Gradle 8.6+, you
can also just run `gradle assembleDebug` directly.)

## Install & set as home

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then on the device: press Home and pick **cynexc Lounge** as the default launcher
(or Settings → Apps → Default apps → Home app). On stock Android TV the old home
button behaviour varies by device; `adb shell` can also set it:

```bash
adb shell cmd package set-home-activity com.cynexc.lounge/.MainActivity
```

To go back to the stock launcher, set the home app again in Settings, or
`adb uninstall com.cynexc.lounge`.

## What it does

- Full-screen WebView, landscape, keep-screen-on, immersive (no system bars).
- `Launcher.listApps()` enumerates leanback + regular launcher activities and
  returns each app's package, label and icon (as a base64 PNG) to the page, plus a
  **Settings** entry. The page renders them as the "Your apps" row; unknown apps
  get a colour from the cynexc palette, known ones (YouTube, Netflix, Prime,
  YouTube Music, Disney+, Jellyfin, LocalSend) get their brand accent + glyph.
- `Launcher.launch(pkg)` opens the app (leanback intent first, then normal), or
  system Settings for the Settings tile.
- D-pad: ◀ ▶ move along the app row, ▲ returns to the Stage, OK/Enter opens the
  focused app. The focused tile lights the room in its colour; the room dims after
  20s idle and wakes on any key.
- Back is intentionally a no-op — this is the home screen.

## Customise

- **The whole look** is `assets/index.html` — colours are CSS variables at the top
  (`--cx` is the cyan lamp, `--wall` the backdrop). The Stage content
  (`[Featured title]`, etc.) is placeholder; wire it to real "continue watching"
  data if you add a content source.
- **App accents / glyphs**: edit `PKG_META` in the page's script to add packages.
- **App name / package id**: `applicationId` in `app/build.gradle.kts` and
  `app_name` in `res/values/strings.xml`.
- **Icon / TV banner**: `res/drawable/ic_launcher_foreground.xml` and
  `res/drawable/banner.xml` (drop in a 320×180 PNG banner if you prefer raster).

## Notes & caveats

- `QUERY_ALL_PACKAGES` is declared because a launcher legitimately needs to see
  and open other apps; Play Store listings require a justification for it (not an
  issue for sideloading).
- `minSdk` is 26. Lounge itself targets Android 9+; raise `minSdk` to 28 in
  `app/build.gradle.kts` if you want to match that.
- This is a lightweight WebView launcher, not a port of Lounge's native
  Compose/Rust app — it recreates the *look* and basic launch behaviour.
