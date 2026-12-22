package com.sunny.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.app.SearchManager
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import androidx.core.app.ActivityCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var language = "hi-IN"
    private var pitch = 0.85f
    private var rate = 0.88f
    private lateinit var statusText: TextView
    private lateinit var heardText: TextView
    private lateinit var replyText: TextView
    private lateinit var listenButton: Button
    private lateinit var hindiButton: Button
    private lateinit var englishButton: Button
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 12, 22)
        window.navigationBarColor = Color.rgb(8, 12, 22)

        val prefs = getSharedPreferences("jarvis", MODE_PRIVATE)
        pitch = prefs.getFloat("pitch", 0.85f)
        rate = prefs.getFloat("rate", 0.88f)
        language = prefs.getString("language", "hi-IN") ?: "hi-IN"
        tts = TextToSpeech(this, this)
        buildScreen()
        requestMicPermission()
    }

    private fun buildScreen() {
        val bg = Color.rgb(8, 12, 22)
        val panel = Color.rgb(18, 27, 43)
        val cyan = Color.rgb(0, 220, 230)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 36, 24, 24)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "A.R.I.S"
            textSize = 30f
            setTextColor(cyan)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        layout.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "PERSONAL VOICE ASSISTANT"
            textSize = 11f
            letterSpacing = 0.18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        layout.addView(subtitle, matchWrap())

        statusText = TextView(this).apply {
            text = "SYSTEM READY"
            textSize = 13f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            setPadding(0, 34, 0, 20)
        }
        layout.addView(statusText, matchWrap())

        val core = TextView(this).apply {
            text = "◉"
            textSize = 56f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            background = rounded(Color.rgb(15, 36, 52), 120f)
            contentDescription = "ARIS core"
        }
        layout.addView(core, LinearLayout.LayoutParams(120, 120).apply { bottomMargin = 20 })
        val langRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        hindiButton = Button(this).apply { text = "हिन्दी"; setOnClickListener { setLanguage("hi-IN") } }
        englishButton = Button(this).apply { text = "English"; setOnClickListener { setLanguage("en-IN") } }
        langRow.addView(hindiButton, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8 })
        langRow.addView(englishButton, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = 8 })
        layout.addView(langRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 24 })

        heardText = cardText(panel).apply { text = "You said / आपने कहा:\n—" }
        layout.addView(heardText, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })

        replyText = cardText(panel).apply { text = "ARIS:\nनमस्ते! मैं तैयार हूँ। बोलने के लिए नीचे दबाएँ।" }
        layout.addView(replyText, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 28 })

        listenButton = Button(this).apply {
            text = "🎙  TAP TO TALK"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.BLACK)
            background = rounded(cyan, 28f)
            setOnClickListener { startListening() }
        }
        layout.addView(listenButton, LinearLayout.LayoutParams(-1, -2))

        val settings = Button(this).apply {
            text = "VOICE SETTINGS"
            setOnClickListener { showVoiceSettings() }
        }
        layout.addView(settings, matchWrap())
        val background = Button(this).apply {
            text = "START BACKGROUND LISTENING"
            setOnClickListener {
                val micGranted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                val notificationsGranted = android.os.Build.VERSION.SDK_INT < 33 ||
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (!micGranted || !notificationsGranted) {
                    requestMicPermission()
                    statusText.text = "PERMISSIONS NEEDED • ALLOW AND TAP START AGAIN"
                } else {
                    try {
                        startForegroundService(Intent(this@MainActivity, WakeService::class.java))
                        statusText.text = "WAKE MODE STARTED • KEEP NOTIFICATION VISIBLE"
                    } catch (e: Exception) {
                        statusText.text = "Could not start • open ARIS and try again"
                    }
                }
            }
        }
        layout.addView(background, matchWrap())
        val stop = Button(this).apply {
            text = "STOP BACKGROUND LISTENING"
            setOnClickListener {
                stopService(Intent(this@MainActivity, WakeService::class.java))
                statusText.text = "SYSTEM READY"
            }
        }
        layout.addView(stop, matchWrap())
        val teach = Button(this).apply {
            text = "TEACH A REPLY"
            setOnClickListener { showTeachDialog() }
        }
        layout.addView(teach, matchWrap())
        val note = TextView(this).apply {
            text = "Wake mode uses Android speech recognition. Keep the listening notification visible. Voice identity is not verified."
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        layout.addView(note, matchWrap())

        val scroll = android.widget.ScrollView(this).apply { addView(layout); isFillViewport = true }
        setContentView(scroll)
        setLanguage(language)
    }

    private fun cardText(color: Int) = TextView(this).apply {
        textSize = 15f
        setTextColor(Color.WHITE)
        setPadding(18, 18, 18, 18)
        background = rounded(color, 16f)
        minHeight = 90
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)

    private fun setLanguage(locale: String) {
        language = locale
        getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("language", locale).apply()
        hindiButton.alpha = if (locale == "hi-IN") 1f else 0.55f
        englishButton.alpha = if (locale == "en-IN") 1f else 0.55f
        statusText.text = if (locale == "hi-IN") "SYSTEM READY • HINDI" else "SYSTEM READY • ENGLISH"
        if (ttsReady) configureVoice(locale)
    }

    private fun requestMicPermission() {
        val missing = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.RECORD_AUDIO)
        }
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 41)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41) {
            val micGranted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            statusText.text = if (micGranted) "MICROPHONE READY • TAP START AGAIN" else "MICROPHONE PERMISSION REQUIRED"
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "Speech recognition unavailable"
            reply("आपके फोन में speech recognition service उपलब्ध नहीं है।")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestMicPermission()
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
            recognizer.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { statusText.text = "LISTENING..." }
                override fun onBeginningOfSpeech() { statusText.text = "HEARING YOU..." }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { statusText.text = "PROCESSING..." }
                override fun onError(error: Int) {
                    statusText.text = "TRY AGAIN"
                    replyText.text = "ARIS:\nआवाज़ समझ नहीं आई। कृपया दोबारा कोशिश करें।"
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    heardText.text = "You said / आपने कहा:\n$spoken"
                    handleCommand(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PROMPT, if (language == "hi-IN") "ARIS सुन रहा है..." else "ARIS is listening...")
            }
            recognizer.startListening(intent)
        }
    }

    private fun showTeachDialog() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 16, 32, 16)
        }
        val phrase = android.widget.EditText(this).apply { hint = "Exact command phrase" }
        val answer = android.widget.EditText(this).apply { hint = "Reply to remember" }
        content.addView(phrase)
        content.addView(answer)
        android.app.AlertDialog.Builder(this).setTitle("Teach a local reply")
            .setView(content)
            .setPositiveButton("Save") { _, _ ->
                if (phrase.text.isNotBlank() && answer.text.isNotBlank()) {
                    LearnedReplies.save(this, phrase.text.toString(), answer.text.toString())
                    statusText.text = "REPLY SAVED"
                }
            }.setNeutralButton("Forget") { _, _ ->
                LearnedReplies.remove(this, phrase.text.toString())
                statusText.text = "REPLY REMOVED"
            }.setNegativeButton("Cancel", null).show()
    }

    private fun handleCommand(raw: String) {
        val q = raw.lowercase(Locale.ROOT)
        if (raw.any { it.code in 0x0900..0x097F }) setLanguage("hi-IN")
        else if (raw.any { it in 'a'..'z' || it in 'A'..'Z' }) setLanguage("en-IN")
        if (runPhoneCommand(raw)) return
        val answer = LearnedReplies.find(this, raw) ?: when {
            q.contains("time") || q.contains("समय") || q.contains("बजे") -> {
                val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                if (language == "hi-IN") "अभी समय $time है।" else "The time is $time."
            }
            q.contains("hello") || q == "hi" || q.contains("नमस्ते") || q.contains("हेलो") ->
                if (language == "hi-IN") "नमस्ते! बताइए, मैं आपकी क्या मदद करूँ?" else "Hello. How can I help you?"
            q.contains("your name") || q.contains("तुम्हारा नाम") ->
                if (language == "hi-IN") "मेरा नाम ARIS है।" else "My name is ARIS."
            q.contains("help") || q.contains("मदद") ->
                if (language == "hi-IN") "अभी मैं greeting, time और basic commands समझ सकता हूँ।" else "I can currently handle greetings, time, and basic demo commands."
            else ->
                if (language == "hi-IN") "मैंने आपकी बात सुनी, लेकिन यह command अभी मेरे demo में उपलब्ध नहीं है।" else "I heard you, but that command is not available in this starter demo yet."
        }
        reply(answer)
    }


    private fun runPhoneCommand(raw: String): Boolean {
        val q = raw.lowercase(Locale.ROOT).trim()
        try {
            when {
                q.contains("search") || q.contains("google") || q.contains("सर्च") || q.contains("खोजो") || q.contains("खोज") -> {
                    val query = raw.replace(Regex("(?i)\\b(search|search for|google)\\b"), "")
                        .replace(Regex("सर्च|खोजो|खोज"), "").trim()
                    if (query.isBlank()) {
                        reply(if (language == "hi-IN") "क्या सर्च करना है?" else "What should I search for?")
                    } else {
                        startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query))
                        reply(if (language == "hi-IN") "$query के लिए वेब सर्च खोल रही हूँ।" else "Opening web search for $query.")
                    }
                    return true
                }
                q.contains("wifi") || q.contains("वाईफाई") -> {
                    startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    reply(if (language == "hi-IN") "वाई-फाई सेटिंग खोल रही हूँ।" else "Opening Wi-Fi settings.")
                    return true
                }
                q.contains("bluetooth") || q.contains("ब्लूटूथ") -> {
                    startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    reply(if (language == "hi-IN") "ब्लूटूथ सेटिंग खोल रही हूँ।" else "Opening Bluetooth settings.")
                    return true
                }
                q.contains("settings") || q.contains("सेटिंग") -> {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                    reply(if (language == "hi-IN") "फोन सेटिंग खोल रही हूँ।" else "Opening phone settings.")
                    return true
                }
                q.contains("call") || q.contains("phone") || q.contains("कॉल") || q.contains("फोन लगाओ") -> {
                    val number = raw.filter { it.isDigit() || it == '+' }
                    if (number.count { it.isDigit() } < 5) {
                        reply(if (language == "hi-IN") "किस नंबर पर कॉल करना है? अभी मैं डायलर खोल सकती हूँ।" else "Please say a phone number. I can open the dialer for you.")
                    } else {
                        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                        reply(if (language == "hi-IN") "डायलर खोल रही हूँ। कॉल करने से पहले नंबर जाँच लें।" else "Opening the dialer. Review the number before calling.")
                    }
                    return true
                }
                q.contains("open youtube") || q.contains("youtube kholo") || q.contains("यूट्यूब खोलो") ->
                    return launchApp("com.google.android.youtube", "YouTube")
                q.contains("open whatsapp") || q.contains("whatsapp kholo") || q.contains("व्हाट्सऐप खोलो") ->
                    return launchApp("com.whatsapp", "WhatsApp")
                q.contains("open chrome") || q.contains("chrome kholo") || q.contains("क्रोम खोलो") ->
                    return launchApp("com.android.chrome", "Chrome")
            }
        } catch (_: Exception) {
            reply(if (language == "hi-IN") "यह ऐप या सेटिंग इस फोन पर उपलब्ध नहीं है।" else "That app or setting is unavailable on this phone.")
            return true
        }
        return false
    }

    private fun launchApp(packageName: String, label: String): Boolean {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            reply(if (language == "hi-IN") "$label इस फोन में नहीं मिला।" else "$label is not installed.")
        } else {
            startActivity(launch)
            reply(if (language == "hi-IN") "$label खोल रही हूँ।" else "Opening $label.")
        }
        return true
    }

    private fun configureVoice(localeTag: String) {
        val engine = tts ?: return
        val target = Locale.forLanguageTag(localeTag)
        val result = engine.setLanguage(target)
        val matching = engine.voices.orEmpty()
            .filter { it.locale.language == target.language && it.quality >= Voice.QUALITY_NORMAL }
            .maxByOrNull { it.quality }
        if (matching != null) {
            engine.voice = matching
        } else if (result == TextToSpeech.LANG_MISSING_DATA ||
                   result == TextToSpeech.LANG_NOT_SUPPORTED) {
            statusText.text = "Install a " + target.displayLanguage + " voice in Android Text-to-speech settings"
        }
        engine.setPitch(pitch)
        engine.setSpeechRate(rate)
    }

    private fun showVoiceSettings() {
        val engine = tts ?: return
        if (!ttsReady) return
        val prefs = getSharedPreferences("jarvis", MODE_PRIVATE)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 16, 32, 16)
        }
        fun slider(label: String, initial: Float, change: (Float) -> Unit) {
            content.addView(TextView(this).apply { text = label })
            val bar = android.widget.SeekBar(this).apply {
                max = 100
                progress = ((initial - 0.5f) * 100).toInt().coerceIn(0, 100)
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(bar: android.widget.SeekBar?, value: Int, fromUser: Boolean) {
                        if (fromUser) change(0.5f + value / 100f)
                    }
                    override fun onStartTrackingTouch(bar: android.widget.SeekBar?) {}
                    override fun onStopTrackingTouch(bar: android.widget.SeekBar?) {}
                })
            }
            content.addView(bar)
        }
        slider("Pitch (lower = deeper)", pitch) { pitch = it; prefs.edit().putFloat("pitch", it).apply() }
        slider("Speed", rate) { rate = it; prefs.edit().putFloat("rate", it).apply() }
        android.app.AlertDialog.Builder(this).setTitle("Voice settings").setView(content)
            .setPositiveButton("Preview") { _, _ ->
                configureVoice(language)
                engine.speak(if (language == "hi-IN") "नमस्ते, मैं ARIS हूँ।" else "Hello, I am ARIS.", TextToSpeech.QUEUE_FLUSH, null, "preview")
            }.setNegativeButton("Close", null).show()
    }

    private fun reply(message: String) {
        replyText.text = "ARIS:\n$message"
        statusText.text = "READY"
        if (ttsReady) {
            configureVoice(language)
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "aris_reply")
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) configureVoice(language)
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
