# Clipboard Sync

Shared text clipboard between Android and Windows on the same local network.

## Download

Open the repository's **Actions** tab, choose the latest successful build, and download:

- `ClipboardSync-Android` - contains `app-debug.apk`
- `ClipboardSync-Windows` - contains `ClipboardSync.exe`

The app is built automatically; Android Studio is not required on the phone or computer.

## Install on Windows

1. Download `ClipboardSync.exe`.
2. Run it once.
3. Allow private-network access in Windows Firewall if prompted.
4. Keep the window open and note the six-digit PIN.

## Install on Android

1. Download `app-debug.apk`.
2. Open the APK on the Android phone.
3. Allow installation from this source if Android asks.
4. Open Clipboard Sync.
5. Enter the Windows computer's IP address and the PIN.
6. Tap **Start sync**.

To find the Windows IP, run `ipconfig` in Windows Command Prompt and use the IPv4 address of the active Wi-Fi adapter.

## Build the project yourself

Every push to `main` automatically builds both applications through GitHub Actions.

For a local Windows build:

```bat
cd windows
go mod download
go build -o ClipboardSync.exe .
```

For the Android source project, open the `android` folder in Android Studio.
