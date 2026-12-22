# BirToolbox

Ultra-tiny, **100% offline**, zero-dependency, zero-WebView Android toolbox packing **32 native smartphone utility tools** into a single sub-100 KB APK.

## Why It's So Small
- **Zero Gradle bloat**, **zero AndroidX/Compose**, **zero Kotlin stdlib**, **zero third-party libraries**
- Pure Java + Android platform SDK (`minSdk 26`, `targetSdk 35`)
- Compiled directly with `aapt2` + `javac --release 11` + `d8 --release` + `zip -9` + `zipalign` + `apksigner`
- **No WebView** anywhere in the app — every UI screen and sensor dial is native Android `View`/`Canvas`

## Tools Included (32 Offline Utilities)
Researched via Keenable across preinstalled tools on **Google Pixel**, **Samsung One UI**, **Xiaomi HyperOS**, **OnePlus/OPPO**, and **iOS (iPhone)**:

| Category | Tools |
|---|---|
| **Math & Finance** | Scientific/Basic Calculator (with history & expression parser), Unit Converter (9 categories), Number Base Converter (`DEC`/`HEX`/`OCT`/`BIN`), Finance (Tip/Split, Discount, Loan EMI), BMI & Age/Date Diff, Random/Coin/Dice (D6/D20/Range) |
| **Time & Date** | World Clock (9 timezones), Alarms (`AlarmManager` + Notification + Ringtone + Vibrate), Stopwatch (with laps), Countdown Timer / Pomodoro presets, Offline Calendar with per-date notes |
| **Productivity & Security** | Auto-saved Offline Notes (word/char count), Checklist/Todo, Password Generator + **AES-256-GCM PBKDF2 Encrypted Vault**, Text Tools (case, Base64, SHA-256, MD5) |
| **Sensors & Measure** | Compass (magnetometer + accelerometer dial), Bubble Level & Protractor, Calibrated Physical Ruler (`mm`/`cm`/`in`), Sound/dB Meter (mic RMS), Light/Lux Meter, Metal Detector (`µT`), Step Counter, Barometer/Altimeter (`hPa` + altitude) |
| **Optics & Camera** | Flashlight/Torch + SOS Morse Strobe + Screen Light, Camera2 Magnifier (1×–4× zoom), Front Camera Mirror, RGB/HEX Color Picker, **Pure-Java Offline QR Code Generator** (V1–V4 Byte mode, EC-L) |
| **Audio, Files & System** | Voice Recorder (AAC/M4A record/play/delete), Sine Tone Generator & BPM Metronome, Offline File Manager (with ZIP compress & zip-slip-safe unzip), Device/Battery/Sensor Info |

## Building
All builds run in GitHub Actions (`.github/workflows/build.yml`). Push to `main` or trigger **workflow_dispatch** to build and download `birtoolbox-apk`.
