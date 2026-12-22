# BirToolbox v2.0

Ultra-tiny, **100% offline**, zero-dependency, zero-WebView Android toolbox packing **42 native smartphone apps & utilities** — designed so that if you strip every preinstalled app off a phone, you won't miss anything.

## Why It's So Small
- **Zero Gradle bloat**, **zero AndroidX/Compose**, **zero Kotlin stdlib**, **zero third-party libraries**
- Pure Java + Android platform SDK (`minSdk 26`, `targetSdk 35`) with Android 15/16 edge-to-edge `WindowInsets`
- Compiled directly with `aapt2` + `javac --release 11` + `d8 --release` + `zip -9` + `zipalign` + `apksigner`
- **No WebView** anywhere in the app — every UI screen, camera capture, PDF page, and sensor dial is native Android

## Apps & Tools Included (42 Offline Utilities)
| Category | Tools |
|---|---|
| **Core Phone Apps** | **Camera** (photo capture JPEG -> `DCIM/BirToolbox`, flip, torch, zoom), **Gallery** (`MediaStore` grid, fullscreen, rotate, B&W scan), **Contacts** (CRUD, search, dial/SMS), **Music Player** (`MediaStore` + seekbar + file picker), **Video Player** (native `VideoView` + controls), **PDF Reader** (native `PdfRenderer`), **Paint / Whiteboard** (colors, undo, eraser, save PNG), **Safety / ICE** (Medical ID + emergency dial + siren), **Read Aloud (TTS)** (offline `TextToSpeech` + speed) |
| **Math & Finance** | Scientific/Basic Calculator (parser + history), Unit Converter (9 categories), Number Base Converter (`DEC`/`HEX`/`OCT`/`BIN`), Finance (Tip/Split, Discount, Loan EMI), BMI & Age/Date Diff, Random/Coin/Dice |
| **Time & Date** | World Clock (9 timezones), Alarms (`AlarmManager` + Notification + Ringtone + Vibrate), Stopwatch (laps), Countdown Timer / Pomodoro, Offline Calendar with per-date notes |
| **Productivity & Security** | Multi-Note Manager (titled notes, create/edit/delete), Checklist/Todo, Password Generator + **AES-256-GCM PBKDF2 Vault**, Text Tools (case, Base64, SHA-256, MD5) |
| **Sensors & Measure** | Compass dial, Bubble Level & Protractor, Calibrated Screen Ruler (`mm`/`cm`/`in`), Sound/dB Meter, Light/Lux Meter, Metal Detector (`µT`), Step Counter, Barometer/Altimeter |
| **Optics & Light** | Flashlight + SOS Morse + Screen Light, Camera2 Magnifier (1×–4× zoom), Front Mirror, **Doc Scanner** (B&W high-contrast capture), RGB/HEX Color Picker, **Pure-Java QR Generator** (V1–V4 Byte mode, EC-L) |
| **Audio, Files & System** | Voice Recorder (AAC/M4A record/play/delete), Sine Tone Generator & BPM Metronome, File Manager (New Folder, Delete, Inline Text Editor, built-in image viewer, ZIP & zip-slip-safe unzip), Device/Battery/Sensor Info |

## Building
All builds run in GitHub Actions (`.github/workflows/build.yml`). Push to `main` or trigger **workflow_dispatch** to build and download `birtoolbox-apk`.
