# BirToolbox v3.0

Ultra-tiny, **100% offline**, zero-dependency, zero-WebView, **zero-`INTERNET`-permission** Android toolbox packing **64 native smartphone apps & utilities** — designed so if you wipe every preinstalled app off an iPhone, Samsung Galaxy, Xiaomi, or Google Pixel, you won't miss a single thing.

## Why It's So Small
- **Zero Gradle bloat**, **zero AndroidX/Compose**, **zero Kotlin stdlib**, **zero third-party libraries**
- Pure Java + Android platform SDK (`minSdk 26`, `targetSdk 35`) across just **3 Java files (1,494 LOC)**
- Shared engines (`camView`, `playPcm`, `onSensor`, `crud`, `ticker`, `qrBmp`, `code128Bmp`) + indexed dispatch eliminate boilerplate
- Compiled directly with `aapt2` + `javac -g:none --release 11` + **R8 full-mode shrinking/lambda-merging** (`r8.pro`) + `7z`/`zip -9` (with stored `resources.arsc`) + `zipalign` + ECDSA P-256 `apksigner`
- **No WebView** and **no `INTERNET` permission** anywhere in the manifest

## All 64 Offline Apps Included
| Category | Apps |
|---|---|
| **Comm (5)** | **Phone** (DTMF dialpad, call, call log), **Messages** (SMS send & inbox), **Contacts** (CRUD, import phone contacts, `.vcf` export), **Mail** (offline drafts, `.eml` viewer, `mailto:`), **Morse** (text↔Morse + flashlight/beep/vibrate TX) |
| **Media (10)** | **Camera** (JPEG photo + MP4 video, flip, torch, zoom), **Gallery** (grid, Rotate, B&W, Sepia, Invert, Save PNG), **Music**, **Video**, **Podcasts** (`0.75×–2.0×` speed, `−15s/+30s`, resume), **Recorder** (AAC/M4A), **Books/PDF** (PDF + EPUB + TXT/MD), **Paint** (save PNG), **Screen Rec** (`MediaProjection` MP4), **Sounds** (White/Pink/Brown Noise, Sine Tone, Metronome) |
| **Work (9)** | **Notes** (multi-note), **Reminders** (checklist), **Journal** (mood diary), **Calendar** (per-date events), **Files** (browse, `+Dir`, text editor, image viewer, ZIP/Unzip), **Passwords** (Generator + **AES-256-GCM Vault** + **RFC 6238 TOTP 2FA**), **Translate** (8-language phrasebook + custom dict + TTS), **Read Aloud (TTS)**, **Text Tools** (stats, case, Base64, URL, SHA-256, MD5) |
| **Clock (4)** | **World Clock** (9 zones), **Alarms** (`AlarmManager` + Notification + Ringtone + Vibrate), **Stopwatch** (laps), **Timer** (Pomodoro presets + custom) |
| **Finance (7)** | **Calculator** (scientific expression parser + history), **Units** (9 categories), **Currency** (offline FX with editable rates), **Finance** (Tip/Split, Discount, Loan EMI), **Wallet** (offline passes -> QR + Code 128B barcode), **Portfolio** (P&L + expenses), **Bases/RNG** (`DEC`/`HEX`/`OCT`/`BIN` + Coin/Dice) |
| **Nav (10)** | **Maps/GPS** (Lat/Lon, Speedometer, Parked Car, Waypoint Bearing, Breadcrumb Plotter), **Weather** (Barometer Zambretti forecast, NOAA Sunrise/Sunset/Moon, Dew Point), **Compass**, **Level/Trig** (2-axis bubble + height/distance estimator), **Ruler** (`cm`/`in`), **Altimeter**, **dB Meter**, **Lux Meter**, **Metal Detector**, **Sensor Lab** (Proximity, Gyro, Gravity, Linear Accel) |
| **Health (6)** | **Heart Rate** (rear camera + LED PPG BPM), **Health Hub** (Steps, Water tracker, Meds, BMI), **Workout** (HIIT/Tabata interval timer), **Breathe** (animated Box 4-4-4-4), **Safety/ICE** (Medical ID + ICE dial + Siren), **Find My** (offline BLE RSSI distance radar) |
| **Tools (13)** | **Doc Scan** (B&W PNG), **Magnifier** (1×–4×), **Mirror** (front cam), **Code Scan** (1D Code 39 camera scanner), **Flashlight** (Torch + SOS + Screen Light), **QR/Barcode** (V1–V4 QR + Code 128B), **Color Pick** (RGB/HEX), **IR Remote** (`ConsumerIrManager` NEC 38 kHz), **NFC Reader** (UID/Tech/NDEF), **Controls** (Brightness/Volumes/Settings), **Device Care** (Diagnostics, Large Files, App Manager), **Shortcuts** (Night/Study/Emergency modes + custom routines), **LAN & Tips** (Wi-Fi/LAN info + offline reference) |

## Building
All builds run in GitHub Actions (`.github/workflows/build.yml`). Push to `main` or trigger **workflow_dispatch** to build and download `birtoolbox-apk`.
