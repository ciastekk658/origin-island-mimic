# Origin Island Mimic

This application mirrors playback from any media player (Spotify, YT Music, etc.) 
by presenting it as its own `MediaSession` and media notification, using a package name 
from the Origin Island whitelist (default: `com.apple.android.music`).

## Changing the package name
`gradle.properties` → `MIMIC_APP_ID=...`
or during the build process: `gradle assembleDebug -PMIMIC_APP_ID=com.other.app`

## Building
Requirements: JDK 17, Android SDK (platform 35, build-tools 35).
- Android Studio: File → Open → select this folder → Build → Build APK(s)
- Command line (requires `gradle` 8.9+): `gradle assembleDebug`
  APK location: `app/build/outputs/apk/debug/app-debug.apk`
  (Android Studio will automatically generate the Gradle wrapper; it is not included in the ZIP file.)

## Installation and configuration
1. Uninstall the actual Apple Music app (the identical package name will cause a conflict).
2. Install the APK.
3. Android 13+: Settings → Apps → Origin Island Mimic → ⋮ → "Allow restricted settings".
4. In the app: grant notification access, enable notifications, set battery usage to "unrestricted," and enable autostart.
5. Start playing music in Spotify (or another app) or tap "Send Island Test".
6. If the "island" does not appear: check Settings → "Silent audio path".
