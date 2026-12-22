# ARIS — Android Voice Assistant

ARIS (Advanced Responsive Intelligence System) is a native Android Hindi/English voice-assistant project.

## Included now
- Tap-to-talk speech recognition using Android SpeechRecognizer.
- Saved Hindi/English preference and spoken replies through Android TextToSpeech.
- Adjustable voice pitch and speed.
- Experimental foreground wake-phrase loop for **ARIS** (including common Hindi renderings).
- Local phrase-to-reply teaching stored on the device.
- Basic time, date, greeting, name, and help commands.
- When ARIS is open, voice commands can open web search, the phone dialer, Wi-Fi/Bluetooth/system settings, and supported installed apps (YouTube, WhatsApp, Chrome).

## Important limitations
- The wake phrase loop is **not** a dedicated low-power hotword engine. It can miss the wake phrase, use battery, and stop when Android/OEM background restrictions intervene.
- Background listening requires microphone permission and an ongoing notification. Start it manually while ARIS is visible; Android restricts starting microphone foreground services from the background.
- Phone actions are intentionally user-mediated: ARIS opens the dialer rather than placing calls automatically.
- App-opening and system actions from tap-to-talk require ARIS to be in the foreground. Android may block launching activities directly from a background service.
- Voice identity/owner recognition is not implemented.
- A general online AI brain is not connected yet. It requires a remote AI provider or a self-hosted backend; there is no safe, unlimited, free AI endpoint to embed in the APK. Never put private API keys directly in a public repository or APK.
- Integrated search-result reading, reminders, broad automation, and smart-glasses integration are not implemented yet.

## Build
1. Open this project in Android Studio.
2. Use JDK 17 and Android SDK 35.
3. Connect an Android phone, grant microphone and notification permissions.
4. Use **START BACKGROUND LISTENING** while ARIS is visible. The ongoing notification indicates listening mode; use its Stop action, say "ARIS stop listening", or use the app's stop button to end it.
5. Build an APK using **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Minimum Android version: Android 8.0 (API 26). Speech recognition availability and language support depend on the installed Android speech service.
