# Origin Island Mimic

Aplikacja odbija odtwarzanie z dowolnego odtwarzacza (Spotify, YT Music, ...)
jako własną MediaSession + powiadomienie multimedialne, pod package name
aplikacji z whitelisty Origin Island (domyślnie `com.apple.android.music`).

## Zmiana package name
`gradle.properties` → `MIMIC_APP_ID=...`
albo przy budowaniu: `gradle assembleDebug -PMIMIC_APP_ID=com.inna.aplikacja`

## Budowanie
Wymagania: JDK 17, Android SDK (platform 35, build-tools 35).
- Android Studio: File → Open → ten folder → Build → Build APK(s)
- Linia poleceń (jeśli masz `gradle` 8.9+): `gradle assembleDebug`
  APK: `app/build/outputs/apk/debug/app-debug.apk`
  (Android Studio sam wygeneruje gradle wrapper; w ZIP-ie go nie ma.)

## Instalacja i konfiguracja
1. Odinstaluj prawdziwe Apple Music (ten sam package name = konflikt).
2. Zainstaluj APK.
3. Android 13+: Ustawienia → Aplikacje → Origin Island Mimic → ⋮ → "Zezwól na ustawienia z ograniczeniami".
4. W aplikacji: nadaj dostęp do powiadomień, zezwól na powiadomienia, ustaw baterię na "bez ograniczeń" + autostart.
5. Włącz muzykę w Spotify itp. albo kliknij "Wyślij test wyspy".
6. Jeśli wyspa się nie pokazuje: Ustawienia → "Cicha ścieżka audio".
