# ECU tuner - kompilacja na Androida

An offline WebView shell around the same single-file suite that lives at the repo
root (`index.html`). The page is copied into `app/src/main/assets/webapp/` at build
time, so the app and the browser version can never drift apart.

## Why a shell and not a port

The suite is already a self-contained, dependency-free page that does all its work
in JavaScript. It needs no network, so the app declares **no permissions at all**.
Two things a phone lacks are bridged in `MainActivity.java`:

| need | bridge |
|---|---|
| dropping a `.bin` (no drag-and-drop on a phone) | `onShowFileChooser` -> `ACTION_OPEN_DOCUMENT` |
| saving the tuned `.bin` (page uses a `blob:` download) | JS click hook -> `AndroidFiles.saveFile()` -> `ACTION_CREATE_DOCUMENT` |

Both go through the Storage Access Framework, so the user picks the file and the
destination and **no storage permission is requested**. The page is served from
`https://appassets.androidplatform.net/` via `WebViewAssetLoader` rather than
`file://`, so it keeps a normal web origin.

## Build locally

Requires JDK 17 and an Android SDK with platform 34 and build-tools 34.0.0.

```bash
cd android
cp ../index.html app/src/main/assets/webapp/index.html
./gradlew :app:assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk
```

## Build in CI

`.github/workflows/android.yml` builds the debug APK on every push to `main`
and on `workflow_dispatch`, and uploads it as the `ecu-tuner-apk` artifact.
Pushing a `v*` tag additionally attaches the APK to a GitHub release.

## Release signing

CI produces a **debug-signed** APK: installable (after allowing unknown sources)
but not suitable for distribution. For a real release, add a keystore and signing
secrets, then an `android.signingConfigs` block and `./gradlew :app:assembleRelease`.

## Specs

| | |
|---|---|
| applicationId | `com.edcsuite.web` |
| minSdk | 24 (Android 7.0) |
| targetSdk / compileSdk | 34 |
| permissions | none |
| dependencies | `androidx.webkit` only |
