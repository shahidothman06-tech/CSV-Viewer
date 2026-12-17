# CSV Tool for Android

Open, view, edit and convert CSV/TSV files on Android. Kotlin + Jetpack Compose, works fully offline.

## Features
- Open CSV/TSV/TXT with the system file picker, or from other apps (Open with / Share).
- Auto-detects delimiter (comma, semicolon, tab, pipe) and encoding (UTF-8, UTF-16, Windows-1256 for Arabic).
- Table with sticky header, search, sort (numbers sort as numbers), filter by column value.
- Edit cells; add, duplicate and delete rows; add, rename and delete columns; undo.
- Find and replace, remove duplicate rows, column stats (sum, average, min, max, unique).
- Save back to the same file, Save as, auto-save.
- Export or share as CSV, TSV, Excel (.xlsx), JSON, PDF, HTML.
- Settings: theme, density, row numbers, delimiter, encoding, header row, auto-save, default export, recent files.
- No permissions and no internet access.

## Build
Open the folder in Android Studio, or from a terminal:

```
gradlew assembleDebug testDebugUnitTest
```

Needs JDK 17+ (Android Studio's bundled JBR works) and Android SDK platform 36.

## Before release
- Set `privacy_policy_url` and `support_email` in `app/src/main/res/values/strings.xml`.
- Create a release keystore (keep it out of git; `*.jks` and `keystore.properties` are ignored).
