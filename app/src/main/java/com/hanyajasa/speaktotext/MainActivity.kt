package com.hanyajasa.speaktotext

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Spinner
import android.widget.TextView
import android.widget.ArrayAdapter
import com.google.android.material.button.MaterialButton
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker

class MainActivity : AppCompatActivity() {
    private lateinit var tvResult: TextView
    private lateinit var tvConfidence: TextView
    private lateinit var btnSpeak: MaterialButton
    private lateinit var spLanguage: Spinner
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var selectedLanguageCode: String = "id-ID"
    private val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startListening()
        } else {
            tvResult.text = getString(R.string.izin_diperlukan)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        tvResult = findViewById(R.id.tvResult)
        tvConfidence = findViewById(R.id.tvConfidence)
        spLanguage = findViewById(R.id.spLanguage)
        val names = resources.getStringArray(R.array.language_names)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names.toList())
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spLanguage.adapter = adapter
        spLanguage.setSelection(0)
        spLanguage.setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                val codes = resources.getStringArray(R.array.language_codes)
                selectedLanguageCode = codes.getOrNull(position) ?: "id-ID"
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
        })
        btnSpeak = findViewById(R.id.btnSpeak)
        btnSpeak.setOnClickListener {
            if (isListening) {
                stopListening()
            } else {
                ensurePermissionAndStart()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopListening()
        speechRecognizer?.destroy()
    }

    private fun ensurePermissionAndStart() {
        val status = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        if (status == PermissionChecker.PERMISSION_GRANTED) {
            startListening()
        } else {
            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvResult.text = ""
            return
        }
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    isListening = false
                    btnSpeak.text = getString(R.string.mulai_bicara)
                }
                override fun onResults(results: Bundle?) {
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = list?.firstOrNull().orEmpty()
                    tvResult.text = text
                    val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                    val first = scores?.firstOrNull()
                    if (first != null) {
                        val percent = (first * 100).toInt().coerceIn(0, 100)
                        tvConfidence.text = getString(R.string.tingkat_keyakinan, percent)
                    } else {
                        tvConfidence.text = ""
                    }
                    isListening = false
                    btnSpeak.text = getString(R.string.mulai_bicara)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = list?.firstOrNull()
                    if (!text.isNullOrEmpty()) tvResult.text = text
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguageCode)
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        tvResult.text = ""
        tvConfidence.text = ""
        speechRecognizer?.startListening(intent)
        isListening = true
        btnSpeak.text = getString(R.string.menghentikan)
    }

    private fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
        btnSpeak.text = getString(R.string.mulai_bicara)
    }
}
