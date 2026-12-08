# One UI 9.5 Glass — native Android HOME launcher

Pure Java, framework-only (no WebView, no third-party libraries).
Target: Galaxy J8 (SM-J810G/DS) · Android 10 (API 29) · minSdk 26 · targetSdk 29 · Java 21 build.

## Build
```
cd android
./gradlew assembleDebug          # → app/build/outputs/apk/debug/app-debug.apk
./gradlew lintDebug              # Android lint
```
Needs JDK 17+ (21 recommended) and an Android SDK with `platforms;android-34` and `build-tools;34.0.0`
(put the path in `android/local.properties` as `sdk.dir=...`). CI does all of this in `.github/workflows/build-apk.yml`.

## Install on the J8
1. Download `OneUI95-Glass-debug.apk` (Actions artifact or Release asset) and open it on the phone.
2. Allow “Install unknown apps” for your browser/files app if asked.
3. Open **One UI 9.5 Glass** → follow the setup (every step is skippable).
4. Press Home → choose **One UI 9.5 Glass** → **Always**
   (or Settings → Apps → ⋮ → Default apps → Home screen app).
5. To go back to Samsung's launcher: same screen, pick **One UI Home**.

## Source map (`app/src/main/java/com/raghav/oneui95`)
| File | Role |
|---|---|
| `MainActivity` | HOME screen: clock, status card, favourites, search pill, dock, gestures |
| `AppRepository`, `AppEntry` | PackageManager scan, real labels/icons/components, favourites, recents, launching |
| `DrawerView`, `AppCell` | Glass app drawer with search + categories |
| `PanelView` | Quick Panel + notification list |
| `NotificationService` | `NotificationListenerService` (needs the user's “Notification access”) |
| `SetupActivity` | First-launch permission walkthrough |
| `SettingsActivity` | One UI-style settings |
| `Sys`, `Battery`, `Palette`, `Prefs`, `Ui` | helpers |
