package com.sunny.jarvis

import android.app.*
import android.content.Intent
import android.os.*
import android.speech.*
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

// Android's recognition service is session based, not a dedicated hotword engine.
class WakeService : Service(), TextToSpeech.OnInitListener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ready = false
    private var running = false
    private var awaitingCommand = false
    private var busy = false
    private val prefs get() = getSharedPreferences("jarvis", MODE_PRIVATE)
    private val retry = Runnable { listen() }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("aris", "ARIS listening", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 1, Intent(this, WakeService::class.java).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(this, "aris")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("ARIS listening")
            .setContentText("Wake word mode is active. Tap to open.")
            .setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
        startForeground(101, notification)
        running = true
        prefs.edit().putBoolean("listening", true).apply()
        tts = TextToSpeech(this, this)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        return START_NOT_STICKY
    }
    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { handler.post { busy = false; schedule(500) } }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) { handler.post { busy = false; schedule(500) } }
            })
        }
        schedule(300)
    }
    private fun schedule(delay: Long) {
        handler.removeCallbacks(retry)
        if (running) handler.postDelayed(retry, delay)
    }
    private fun listen() {
        if (!running || busy) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { stopSelf(); return }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) { schedule(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 2500 else 1200) }
            override fun onResults(results: Bundle?) {
                val raw = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                val q = raw.lowercase(Locale.ROOT)
                val wake = Regex("(?<![a-z])aris(?![a-z])|आरिस|एरिस", RegexOption.IGNORE_CASE)
                val match = wake.find(q)
                if (match != null || awaitingCommand) {
                    val command = if (match != null) q.substring(match.range.last + 1).trim() else q
                    if (command.isBlank()) { awaitingCommand = true; schedule(400) }
                    else {
                        awaitingCommand = false
                        val responseLocale = if (raw.any { it.code in 0x0900..0x097f }) "hi-IN"
                            else (prefs.getString("language", "hi-IN") ?: "hi-IN")
                        val hi = responseLocale == "hi-IN"
                        if (command.contains("stop listening") || command.contains("stop wake") ||
                            command.contains("सुनना बंद") || command.contains("बंद हो जाओ")) {
                            stopSelf()
                            return
                        }
                        val answer = LearnedReplies.find(this@WakeService, command) ?: when {
                            command.contains("time") || command.contains("समय") || command.contains("बजे") ->
                                if (hi) "अभी समय ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())} है।"
                                else "The time is ${SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())}."
                            command.contains("date") || command.contains("तारीख") ->
                                SimpleDateFormat("EEEE, dd MMMM yyyy", if (hi) Locale("hi", "IN") else Locale.US).format(Date())
                            command.contains("name") || command.contains("नाम") -> if (hi) "मेरा नाम ARIS है।" else "My name is ARIS."
                            command.contains("hello") || command.contains("नमस्ते") || command.contains("हेलो") -> if (hi) "नमस्ते। बताइए, क्या करना है?" else "Hello. What can I do for you?"
                            command.contains("help") || command.contains("मदद") ->
                                if (hi) "मैं समय, तारीख, अभिवादन और आपके सिखाए हुए जवाब समझ सकती हूँ। फोन कमांड के लिए ARIS ऐप खोलें।"
                                else "I can tell time and date, greet you, and use replies you teach me. Open the ARIS app for phone actions."
                            else -> if (hi) "यह कमांड अभी उपलब्ध नहीं है। इसे ऐप में सिखा सकते हैं।" else "That command is not available yet. You can teach it in the app."
                        }
                        prefs.edit().putString("last_heard", raw).putString("last_reply", answer).apply()
                        if (ready && tts != null) {
                            busy = true
                            tts?.language = Locale.forLanguageTag(responseLocale)
                            tts?.setPitch(prefs.getFloat("pitch", 0.85f))
                            tts?.setSpeechRate(prefs.getFloat("rate", 0.88f))
                            val result = tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "reply")
                            if (result != TextToSpeech.SUCCESS) { busy = false; schedule(800) }
                        } else schedule(800)
                    }
                } else schedule(500)
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.getString("language", "hi-IN"))
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try { recognizer?.startListening(intent) } catch (_: Exception) { schedule(2500) }
    }
    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        prefs.edit().putBoolean("listening", false).apply()
        super.onDestroy()
    }
}
