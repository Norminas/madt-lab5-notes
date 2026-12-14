# Notes

Notes is an offline Android app for MADT Lab 5 (Viber). Save notes in a SQLite database or a JSON file on your device. No account is needed.

| Choose storage | Edit a note | Confirm sync |
| :---: | :---: | :---: |
| <img src="docs/screenshots/notes.png" width="240" alt="Empty SQLite list with the JSON file tab and New note button"> | <img src="docs/screenshots/editor.png" width="240" alt="Saturday in Kaunas open in the SQLite editor with Delete and Save controls"> | <img src="docs/screenshots/sync.png" width="240" alt="Sync SQLite to JSON dialog warning that matching JSON edits will be replaced"> |

## Run in Android Studio

1. Choose **Open** and select the project folder containing `settings.gradle.kts`.
2. In **SDK Manager**, install **Android SDK Platform 37**. Let Android Studio sync the project using the included Gradle wrapper. The project was tested with **JDK 25**.
3. Select **app**, choose a phone or emulator running **Android 7.0 (API 24)** or later, and click **Run**.

## Use Notes

Choose **SQLite** or **JSON file** to view and edit that list. The app opens SQLite first and remembers your last choice. Switching tabs leaves both lists unchanged.

- **Create** — Tap **New note**, enter a title (up to 120 characters) and text (up to 20,000 characters), then tap **Save**. Neither field can be blank or contain only whitespace.
- **Read or edit** — Tap a note to read it in full. Change the title or text and tap **Save**.
- **Leave without saving** — Tap the back arrow or use Android Back. If you made changes, choose **Discard** to leave or **Cancel** to keep editing.
- **Delete** — Open a saved note, tap the trash icon and confirm **Delete**. This removes only the selected copy and can’t be undone.

The interface follows your device language. It supports English and Lithuanian, with English as the fallback.

## Sync from SQLite to JSON

From either tab, tap **Sync**, then **Sync** again to confirm or **Cancel** to stop. Sync only updates the JSON file. SQLite stays unchanged.

- Sync matches notes by their unique IDs. Two notes with the same title stay separate.
- Sync adds missing SQLite notes to the top of the JSON list. For matching IDs, it **overwrites the JSON title and text** with the SQLite version. Repeating sync creates no extra copies.
- Notes found only in JSON stay there, even after you delete the SQLite original. If you delete only the JSON copy, the next sync restores it from SQLite.

For example, save *Saturday in Kaunas* in SQLite and sync. If you change the meeting time from 10 AM to 11 AM only in JSON, the next sync restores 10 AM. To keep 11 AM in both lists, edit the SQLite note and sync again.

**Both lists are private to the app on this device.** Clearing app data or uninstalling Notes removes both lists, including synced copies.

## Build and test

In PowerShell, run this from the project folder to build the debug APK, run local tests and check lint.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

For instrumentation tests, start **one clean, dedicated emulator** and disconnect all other devices. The two tests that run sync on the app’s actual stores skip if either list already contains notes.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```
