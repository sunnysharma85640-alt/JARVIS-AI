# JARVIS AI — Android Starter

A free native Android starter for a Hindi/English voice assistant.

## Included
- Tap-to-talk speech recognition using Android SpeechRecognizer
- Hindi and English input modes
- Spoken replies through Android TextToSpeech
- Lower pitch and slightly slower speech where the installed TTS voice supports it
- Basic offline-style demo commands (time, greeting, help)

## Not included yet
- Always-on `JARVIS` wake-word detection
- Background microphone foreground service
- Online AI brain / ChatGPT API connection
- Web search, reminders, app automation, or smart-glasses integration

These are planned next stages. Android requires visible microphone permissions and imposes background microphone and battery restrictions. This starter intentionally uses tap-to-talk.

## Open and run
1. Install Android Studio on a computer.
2. Extract this ZIP.
3. In Android Studio choose **Open** and select the extracted `JARVIS-AI-Android` folder.
4. Let Gradle sync. Use JDK 17 and Android SDK 35.
5. Connect an Android phone with USB debugging enabled, or use an emulator.
6. Press Run and grant microphone permission.

## Build an APK
In Android Studio: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
The debug APK is normally created at `app/build/outputs/apk/debug/app-debug.apk`.

## Device requirements
- Minimum Android 8.0 (API 26)
- Microphone and speech recognition service
- Internet may be required by the device's speech recognition provider.
