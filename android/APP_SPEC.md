# Android Companion App Specification

## 1. Architecture & Transport
* **Protocol:** Bluetooth Classic Serial Port Profile (SPP / RFCOMM UUID 00001101-0000-1000-8000-00805F9B34FB). Do not use BLE.
* **Permissions (Android 12+):** Request BLUETOOTH_CONNECT runtime permission. User pairs TalkGlove in Android Settings first.
* **Threading:** Run socket connect() and readLine() on Dispatchers.IO.

## 2. Development Milestones
* **Milestone 1 (Raw Monitor):** List paired devices, connect to HC-05, parse 14-field TG1 lines, display live ADC counts + IMU values, and track good, bad, and lost sequence numbers.
* **Milestone 2 (Calibration & Recognition):** Add Record Flat Hand and Record Fist calibration buttons (SharedPreferences). Port Python rule-based classifier + UNKNOWN reject threshold into Kotlin.
* **Milestone 3 (Speech):** Add Android TextToSpeech to speak stable, non-UNKNOWN signs.
