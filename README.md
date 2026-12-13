<p align="center">
  <img src="docs/icon.png" width="96" alt="Fold Fix icon">
</p>

<h1 align="center">Fold Fix</h1>

<p align="center">
  <b>Your foldable is its own stand.</b><br>
  Keep the cover screen on when you open the phone halfway, so you can stand it up and watch a video.
</p>

<p align="center">
  <a href="https://buymeacoffee.com/mr.ivan.tymoshenko"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" height="52" alt="Buy me a coffee"></a>
</p>

<p align="center">
  <a href="../../releases/latest"><b>⬇ Download the latest APK</b></a>
  &nbsp;·&nbsp; Android 14+ foldables &nbsp;·&nbsp; Free &amp; open source &nbsp;·&nbsp; No ads, no tracking
</p>

<p align="center">
  <a href="../../releases"><img src="https://img.shields.io/github/downloads/IvanTymoshenko/fold-fix/total?label=downloads&color=f2c14e" alt="Total downloads"></a>
  <a href="../../releases/latest"><img src="https://img.shields.io/github/v/release/IvanTymoshenko/fold-fix?label=latest&color=f2c14e" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-14%2B-3DDC84?logo=android&logoColor=white" alt="Android 14+">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/IvanTymoshenko/fold-fix?color=555" alt="MIT license"></a>
</p>

---

## Why this exists

I use an OPPO Find N6 and I don't carry a phone stand. A half-open foldable stands on its own
like a little tent, which is perfect for watching something. But as soon as you open it a bit,
the phone switches to the big inner screen, which is now facing the wrong way.

Fold Fix tells the phone to keep using the cover screen, however far you open it.

## What it does

- **Cover lock**: one tap and only the cover screen works, whatever the angle. Tap again to go
  back to normal.
- **Quick Settings tile**: turn the cover lock on and off from the notification shade.
- **Auto mode**: pick an angle (say 130°). Below it you get the cover screen, past it the inner
  screen turns on like normal. Fold it back down and the cover screen comes back.
- **Always a way back**: while the lock is on there's a notification with a **Turn off** button.
- Live hinge angle in the app, so you can see exactly where your angle is.

<p align="center">
  <img src="docs/screenshots/cover-locked.webp" width="260" alt="Cover lock on">
  &nbsp;
  <img src="docs/screenshots/cover-auto.webp" width="260" alt="Auto mode">
</p>

## How it works

Android foldables have "device states" (closed, half-open, open…) that the phone picks from the
hinge sensor. Android lets the app that's on screen ask for one of those states. Fold Fix asks for
the "cover screen only" state. Because the phone only accepts that from the app on screen, the
tile, the notification and auto mode open a tiny invisible screen for a split second to make the
switch.

## Permissions

- **Notifications**: the "Cover lock is on" notification with its Turn off button.
- **Display over other apps** (auto mode only): Android only lets an app open that invisible
  screen from the background with this permission. Fold Fix never draws anything over other apps.
- **Internet**: only to check GitHub for app updates.

No accounts, no analytics, no ads. Nothing leaves your phone.

## Tested on

- OPPO Find N6, ColorOS 17 (Android 17)

Other foldables on Android 14+ should work if they let apps request the cover screen state. If it
doesn't work on yours, please open an issue with your phone model.

## Updates

The app checks GitHub for new versions and updates itself (you confirm one system dialog).

## Building from source

Want to build Fold Fix yourself? You need:

- **JDK 17 or newer**
- **Android SDK** with platform 36 and build-tools 36.0.0 (Android Studio installs these for you)

**With Android Studio:** *File → Open*, pick the project folder, wait for Gradle to sync, then press
**Run** with your phone connected (USB debugging on).

**From the command line:**

```bash
git clone https://github.com/IvanTymoshenko/fold-fix.git
cd fold-fix
./gradlew assembleDebug                      # → app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest                  # unit tests
```

The debug build installs as a separate app (**Fold Fix Debug**), next to the official one.

**Your own release build:** make a signing key once, then point the build at it with a
`keystore.properties` file in the project folder (it's in `.gitignore`, never commit it):

```bash
keytool -genkeypair -v -keystore ~/my-foldfix.jks -alias foldfix -keyalg RSA -keysize 4096 -validity 36500
```

```properties
storeFile=/home/you/my-foldfix.jks
storePassword=your-password
keyAlias=foldfix
keyPassword=your-password
```

```bash
./gradlew assembleRelease                    # → app/build/outputs/apk/release/app-release.apk
```

Good to know:

- An APK signed with your key can't update the official release (Android checks the signature), so
  uninstall the official app first. Keep your key safe: you need the same key for every update.
- The built-in updater checks this repo's releases. If you publish your own fork, change
  `GITHUB_REPO` in `app/build.gradle.kts` to your repo.

## License

MIT
