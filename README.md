# CBT Manager

CBT Manager is an Android application for working with encrypted `.cbt` files used by CBT or exam-browser style configurations. The app can decrypt `.cbt` files into readable JSON, encrypt edited JSON back into `.cbt`, automatically patch selected configuration fields, and process multiple files in batch mode.

The project is built with Kotlin, Jetpack Compose, Material 3, AndroidX Lifecycle, and Android Storage Access Framework APIs.

## Main Features

- Decode encrypted `.cbt` files into formatted JSON.
- Encode JSON files back into encrypted `.cbt` files.
- Auto-modify decoded CBT payloads using editable `rep.json` replacement rules.
- Batch decode, batch encode, or batch auto-modify multiple files.
- Preview decoded JSON inside the app.
- Copy decoded JSON from the preview panel.
- Persist replacement rules locally with `SharedPreferences`.
- Use Android document pickers, so the app can read and write files selected by the user without broad storage access.
- Register an Android file-view intent for opening `.cbt` files from a file manager.

## Project Status

This is a compact Android app project. It contains the source code, Gradle configuration, resources, and app icon. Build outputs, Gradle caches, APK files, and local tool files are intentionally ignored by `.gitignore`.

Important note: this repository currently does not include Gradle wrapper files such as `gradlew` or `gradle/wrapper/gradle-wrapper.properties`. Open it in Android Studio, or use a locally installed Gradle version compatible with the Android Gradle Plugin.

## Tech Stack

- Language: Kotlin
- UI: Jetpack Compose
- Design system: Material 3
- State: `ViewModel` + `StateFlow`
- Async work: Kotlin coroutines
- File access: Android Storage Access Framework
- Directory output: AndroidX `DocumentFile`
- Crypto: Java Cryptography Architecture
- JSON: `org.json.JSONObject`

## Android Configuration

The app module is configured in `app/build.gradle.kts`.

- Namespace: `com.ridev.cbtmanager`
- Application ID: `com.ridev.cbtmanager`
- Minimum SDK: 26
- Target SDK: 35
- Compile SDK: 35
- Java target: 17
- Kotlin JVM target: 17
- Compose enabled: yes
- Release minification: disabled

## Repository Structure

```text
.
+-- app/
|   +-- build.gradle.kts
|   +-- proguard-rules.pro
|   +-- src/main/
|       +-- AndroidManifest.xml
|       +-- java/
|       |   +-- CbtCrypto.kt
|       |   +-- CbtViewModel.kt
|       |   +-- MainActivity.kt
|       |   +-- CbtManagerApp.kt
|       |   +-- DecodeEncodeScreens.kt
|       |   +-- AutoModifyScreen.kt
|       |   +-- BatchScreen.kt
|       |   +-- Components.kt
|       |   +-- Theme.kt
|       |   +-- Typography.kt
|       +-- res/
|           +-- mipmap/icon.png
|           +-- values/
|               +-- strings.xml
|               +-- themes.xml
+-- gradle/libs.versions.toml
+-- build.gradle.kts
+-- gradle.properties
+-- settings.gradle.kts
+-- .gitignore
```

## What The Code Does

### `MainActivity.kt`

`MainActivity` is the Android entry point. It enables edge-to-edge display, applies `CbtManagerTheme`, creates `CbtViewModel` through `CbtViewModelFactory`, and renders `CbtManagerApp`.

### `CbtManagerApp.kt`

`CbtManagerApp` is the top-level Compose UI. It creates a `Scaffold` with:

- A custom header.
- A bottom navigation bar.
- Four tabs:
  - Decode
  - Encode
  - Auto
  - Batch

It uses `AnimatedContent` to switch between screens with slide and fade transitions.

### `CbtCrypto.kt`

`CbtCrypto` contains the core file transformation logic.

It handles three main tasks:

1. Key derivation
2. `.cbt` decryption/encryption
3. JSON field replacement

The crypto flow is:

1. Derive a 256-bit AES key using PBKDF2 with HMAC-SHA256.
2. Decode the `.cbt` wrapper JSON.
3. If `meta.encrypted` is not true, return the plain payload directly.
4. If encrypted, Base64-decode the payload.
5. Treat the first 16 bytes as the AES IV.
6. Treat the remaining bytes as ciphertext.
7. Decrypt using AES/CBC/PKCS5Padding.
8. Parse the decrypted text as JSON.

Encoding does the reverse:

1. Convert a `JSONObject` payload to UTF-8 bytes.
2. Generate an AES/CBC cipher with a fresh IV.
3. Encrypt the payload.
4. Prefix ciphertext with the IV.
5. Base64-encode the combined bytes.
6. Wrap the result in a `.cbt` JSON structure.

Encoded `.cbt` output looks like this:

```json
{
  "meta": {
    "version": 1,
    "encrypted": true,
    "algorithm": "AES-256-CBC"
  },
  "payload": "base64-encoded-iv-and-ciphertext"
}
```

The replacement system copies the decoded JSON payload, reads replacement keys from `rep.json`, skips empty values, preserves basic value types where possible, and returns both the modified payload and a list of changed fields.

### `CbtViewModel.kt`

`CbtViewModel` owns the app state and file operations.

It stores state in `CbtUiState`, including:

- Selected input file URI and display name.
- Selected output file URI and display name.
- Decoded JSON preview text.
- Current replacement JSON.
- Current operation result.
- Active tab index.
- Batch file list.
- Batch mode.
- Batch output logs.

It exposes operations for:

- Selecting and clearing input/output files.
- Switching tabs.
- Persisting `rep.json`.
- Resetting replacement rules to defaults.
- Decoding one `.cbt` file.
- Encoding one JSON file.
- Auto-modifying one `.cbt` file.
- Running batch operations.

Long-running file work is executed inside `viewModelScope.launch(Dispatchers.IO)`.

### `DecodeEncodeScreens.kt`

This file contains the Decode and Encode screens.

The Decode screen:

- Lets the user select a `.cbt` file.
- Lets the user optionally select an output `.json` file.
- If no output file is selected, it only previews decoded JSON.
- Calls `vm.decode(...)`.
- Displays success, error, and JSON preview states.

The Encode screen:

- Lets the user select a source JSON file.
- Requires an output `.cbt` file.
- Calls `vm.encode(...)`.
- Displays success or error states.

It also contains `getFileName(...)`, a helper that resolves display names from selected Android document URIs.

### `AutoModifyScreen.kt`

The Auto tab performs a complete decode -> patch -> encode pipeline.

The screen lets the user:

- Pick an input `.cbt` file.
- Pick an output `.cbt` file.
- Edit `rep.json` replacement rules.
- Reset rules to defaults.
- Preview active replacement rules.
- Run auto-modification.

When executed, the app:

1. Reads the selected `.cbt` file.
2. Decrypts it into JSON.
3. Applies replacement rules.
4. Re-encrypts the modified JSON.
5. Writes a new `.cbt` file.
6. Shows a summary of changed keys.

### `BatchScreen.kt`

The Batch tab processes multiple files in one run.

Available modes:

- Decode: `.cbt` -> `.json`
- Encode: `.json` -> `.cbt`
- Auto-Mod: `.cbt` -> patched `.cbt`

The user selects multiple input files and one output directory. The app writes output files into the chosen directory with generated names:

- Decode mode: `name.cbt` -> `name.json`
- Encode mode: `name.json` -> `name.cbt`
- Auto-Mod mode: `name.cbt` -> `name_modified.cbt`

The app also shows a result log with success, failure, and total counts.

### `Components.kt`

This file contains shared Compose UI components:

- `FilePickerCard`
- `ActionButton`
- `ResultCard`
- `SectionLabel`
- `StatusChip`
- `AppHeader`
- `CbtBottomBar`
- `CodePreviewBox`
- `InfoBanner`
- `LabeledDivider`

These components keep the screens consistent and handle repeated UI patterns such as file selection, action buttons, status cards, JSON preview, and navigation.

### `Theme.kt` and `Typography.kt`

These files define the app's dark visual theme.

The theme uses:

- Emerald as the primary action color.
- Amber as a secondary/accent color.
- Dark surface colors for the app background.
- Red for error states.
- Material 3 typography with monospace styles for JSON and log text.

### `AndroidManifest.xml`

The manifest declares:

- App label and icon.
- Main launcher activity.
- `READ_EXTERNAL_STORAGE` with `maxSdkVersion=32` for compatibility with older OEM behavior.
- A file-view intent filter intended to allow `.cbt` files to be opened from file managers.

Most file access is handled through Android Storage Access Framework pickers, not direct filesystem paths.

## Replacement Rules (`rep.json`)

The default replacement rules are stored in `DEFAULT_REP_JSON` inside `CbtViewModel.kt`.

Default keys include:

```json
{
  "__comment__": "Fill values you want to change. Leave \"\" to skip.",
  "nama_ujian": "",
  "nama_sekolah": "",
  "logo": "",
  "url": "",
  "timer_status": "",
  "timer": "",
  "msg_status": "",
  "msg": "",
  "token_masuk_status": "",
  "token_masuk": "",
  "token_keluar_status": "",
  "token_keluar": "",
  "link_keluar_status": "",
  "link_keluar": "",
  "allow_copy_paste": "",
  "allow_screenshoot": "",
  "clear_cache": "",
  "custom_ua_status": "",
  "custom_ua": ""
}
```

Rules:

- `__comment__` is ignored.
- Empty strings are ignored.
- JSON null values are ignored.
- Non-empty values are applied to matching keys in the decoded payload.
- If the original value is Boolean, Int, Long, or Double, the app tries to coerce replacement values into the same basic type.
- If a replacement value is the same as the current value, it is not counted as a change.

Example:

```json
{
  "nama_ujian": "Final Exam",
  "nama_sekolah": "Example School",
  "timer_status": true,
  "timer": 90,
  "allow_copy_paste": false
}
```

## App Workflows

### Decode one file

1. Open the Decode tab.
2. Select a `.cbt` file.
3. Optionally select a `.json` output file.
4. Tap `Decrypt .cbt -> JSON`.
5. Review the decoded JSON preview or saved output file.

### Encode one file

1. Open the Encode tab.
2. Select a source `.json` file.
3. Select an output `.cbt` file.
4. Tap `Encrypt JSON -> .cbt`.
5. The output file is written through Android's document picker URI.

### Auto-modify one file

1. Open the Auto tab.
2. Select an input `.cbt` file.
3. Select an output `.cbt` file.
4. Edit `rep.json` rules.
5. Tap `Auto-Modify & Re-Encode`.
6. Review the change summary.

### Batch process files

1. Open the Batch tab.
2. Select a batch mode.
3. Add one or more files.
4. Select an output directory.
5. Tap `Run Batch`.
6. Review the result log.

## Build And Run

### Option 1: Android Studio

1. Open this repository in Android Studio.
2. Let Gradle sync dependencies.
3. Select an emulator or Android device.
4. Run the `app` configuration.

### Option 2: Local Gradle

If you have a compatible Gradle installation and Android SDK configured:

```bash
gradle assembleDebug
```

For release output:

```bash
gradle assembleRelease
```

The generated APK files will be under `app/build/outputs/apk/`, which is ignored by git.

## Dependencies

Dependency versions are centralized in `gradle/libs.versions.toml`.

Main libraries:

- Android Gradle Plugin 8.7.3
- Kotlin 2.1.0
- AndroidX Core KTX
- AndroidX Lifecycle Runtime KTX
- AndroidX Lifecycle ViewModel Compose
- AndroidX Activity Compose
- Compose BOM
- Compose UI
- Compose Material 3
- Compose Material Icons Extended
- AndroidX DocumentFile

## Security Notes

This app is useful for local tooling and controlled workflows, but it should not be treated as production-grade cryptographic storage.

Important security limitations:

- The encryption passphrase and salt are hardcoded in source code.
- AES-CBC does not provide built-in authentication, so encrypted payloads are not tamper-proof by default.
- There is no HMAC or AEAD verification.
- Anyone with the APK or source can recover the embedded crypto constants.

For production use, replace this with a design based on per-user or per-file keys, secure key storage, authenticated encryption such as AES-GCM, and key rotation.

## Git Ignore Policy

The `.gitignore` excludes local and generated files such as:

- `.gradle/`
- `.kotlin/`
- IDE metadata
- `build/`
- `app/build/`
- APK/AAB outputs
- keystore files
- local Android config

Source files, Gradle config, resources, and documentation should remain tracked.

## Known Notes

- `build.gradle.kts` is the canonical root Gradle file.
- `build.gradle (1).kts` appears to be an extracted duplicate and is ignored.
- The app version shown in the UI header is `v2.1`, while Gradle `versionName` is currently `1.0`.
- There are no automated tests in the current project.

## License

No license file is currently included. Add a license before publishing or distributing the project if required.
