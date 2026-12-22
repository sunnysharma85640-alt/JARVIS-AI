# ARIS — Android Voice Assistant

ARIS (Advanced Responsive Intelligence System) is a native Android Hindi/English voice-assistant starter.

## Currently included
- Tap-to-talk speech recognition using Android SpeechRecognizer.
- Hindi and English recognition modes.
- Spoken replies through Android TextToSpeech with adjustable pitch and speed.
- A microphone foreground service that repeatedly opens speech-recognition sessions and looks for the **ARIS** wake phrase (including common Hindi renderings).
- Local phrase-to-reply teaching: save an exact phrase and its reply on the device.
- Basic demo commands such as time, greeting, and name.

## Important limitations
- This is an experimental wake-phrase loop, **not** a dedicated low-power hotword engine. It can miss the wake phrase, consume battery, or stop when Android/OEM background restrictions intervene.
- Background listening requires microphone permission and a visible ongoing notification. Start it manually while the app is open; Android restricts starting microphone foreground services from the background.
- Voice identity/owner recognition is not implemented.
- No online AI brain, web search, reminders, general phone automation, or smart-glasses integration is included yet.

## Build
1. Open this project in Android Studio.
2. Use JDK 17 and Android SDK 35.
3. Connect an Android phone, grant microphone permission, and run the app.
4. Use **START BACKGROUND LISTENING** while the app is visible. The ongoing notification indicates listening mode; use its Stop action or the app's stop button to end it.
5. Build an APK using **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Minimum Android version: Android 8.0 (API 26). Speech recognition availability and language support depend on the installed Android speech service.