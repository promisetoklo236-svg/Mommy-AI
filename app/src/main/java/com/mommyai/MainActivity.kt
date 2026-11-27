package com.mommyai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startListening()
            else status.text = "Microphone permission is needed."
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 60, 32, 32)
        }

        val heading = TextView(this).apply {
            text = "MOMMY AI"
            textSize = 30f
        }

        status = TextView(this).apply {
            text = "Hello! I'm Mommy. How can I help?"
            textSize = 18f
            setPadding(0, 30, 0, 30)
        }

        val listenButton = Button(this).apply {
            text = "TALK TO MOMMY"
            setOnClickListener { requestMicrophone() }
        }

        val settingsButton = Button(this).apply {
            text = "PHONE SETTINGS"
            setOnClickListener {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
            }
        }

        layout.addView(heading)
        layout.addView(status)
        layout.addView(listenButton)
        layout.addView(settingsButton)

        setContentView(layout)
    }

    private fun requestMicrophone() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition is unavailable."
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        speechRecognizer?.setRecognitionListener(object :
            android.speech.RecognitionListener {

            override fun onReadyForSpeech(params: Bundle?) {
                status.text = "I'm listening..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                status.text = "Processing..."
            }

            override fun onError(error: Int) {
                status.text = "I couldn't hear that. Please try again."
            }

            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )
                val command = words?.firstOrNull().orEmpty()
                status.text = "You said: $command"
                handleCommand(command.lowercase(Locale.getDefault()))
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }

        speechRecognizer?.startListening(intent)
    }

    private fun handleCommand(command: String) {
        when {
            "time" in command -> {
                val time = java.text.SimpleDateFormat(
                    "h:mm a", Locale.getDefault()
                ).format(java.util.Date())
                speak("The time is $time")
            }

            "open camera" in command -> {
                openApp(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
            }

            "open settings" in command -> {
                openApp(Intent(android.provider.Settings.ACTION_SETTINGS))
            }

            "open youtube" in command -> {
                openApp(
                    packageIntent("com.google.android.youtube")
                        ?: Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.youtube.com"))
                )
            }

            "open whatsapp" in command -> {
                openApp(
                    packageIntent("com.whatsapp")
                        ?: Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.whatsapp.com"))
                )
            }

            "search for" in command -> {
                val query = command.substringAfter("search for").trim()
                val url = "https://www.google.com/search?q=" +
                    Uri.encode(query)
                openApp(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }

            "hello" in command || "hi mommy" in command -> {
                speak("Hello! I'm here. What would you like me to do?")
            }

            else -> {
                speak("I heard you say $command. I don't know that command yet.")
            }
        }
    }

    private fun packageIntent(packageName: String): Intent? {
        return packageManager.getLaunchIntentForPackage(packageName)
    }

    private fun openApp(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            speak("I couldn't open that.")
        }
    }

    private fun speak(message: String) {
        status.text = message
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "mommy")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
