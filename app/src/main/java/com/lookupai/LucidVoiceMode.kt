package com.lookupai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

@Composable
fun LucidVoiceMode(
    onClose: () -> Unit,
    onTextRecognized: (String) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var listening by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Tap the microphone and start speaking.") }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        status = if (granted) "Permission granted. Tap the microphone to begin." else "Microphone permission is required for speech-to-text."
    }

    DisposableEffect(context) {
        val speechRecognizer = if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
        recognizer = speechRecognizer
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) { listening = true; status = "Listening…" }
            override fun onBeginningOfSpeech() { status = "Listening…" }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false; status = "Transcription ready" }
            override fun onError(error: Int) {
                listening = false
                status = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't hear anything. Try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    else -> "Speech recognition failed. Please try again."
                }
            }
            override fun onResults(results: android.os.Bundle?) {
                listening = false
                transcript = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                status = if (transcript.isBlank()) "No speech detected. Try again." else "Your words are ready to add to the message."
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) transcript = partial
            }
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
        onDispose {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            recognizer = null
        }
    }

    fun startListening() {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val speechRecognizer = recognizer
        if (speechRecognizer == null) {
            status = "Speech recognition is not available on this device."
            return
        }
        transcript = ""
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechRecognizer.startListening(intent)
        } catch (_: Exception) {
            listening = false
            status = "Couldn't start speech recognition. Try again."
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(LucidColors.Background).padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { recognizer?.cancel(); onClose() }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = LucidColors.Ink)
            }
            Spacer(Modifier.weight(1f))
            Text("SPEECH TO TEXT", color = LucidColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(132.dp).background(LucidColors.Surface, CircleShape)
                .border(1.dp, LucidColors.Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(if (listening) 94.dp else 82.dp).background(LucidColors.SurfaceHigh, CircleShape), contentAlignment = Alignment.Center) {
                MicIcon(color = if (listening) LucidColors.Highlight else LucidColors.Ink, iconSize = 38.dp)
            }
        }
        Spacer(Modifier.height(28.dp))
        Text("Speak naturally.", color = LucidColors.Ink, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(9.dp))
        Text(status, color = LucidColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        if (transcript.isNotBlank()) {
            Column(
                Modifier.fillMaxWidth().background(LucidColors.Surface, RoundedCornerShape(17.dp))
                    .border(1.dp, LucidColors.Border, RoundedCornerShape(17.dp)).padding(16.dp)
            ) {
                Text("TRANSCRIPTION", color = LucidColors.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(8.dp))
                Text(transcript, color = LucidColors.Ink, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = { if (listening) recognizer?.stopListening() else startListening() },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LucidColors.Ember, contentColor = Color.White)
        ) {
            MicIcon(color = Color.White, iconSize = 19.dp)
            Spacer(Modifier.width(10.dp))
            Text(if (listening) "Stop listening" else "Start speaking", fontWeight = FontWeight.SemiBold)
        }
        if (transcript.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onTextRecognized(transcript.trim()) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LucidColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = LucidColors.Ink)
            ) { Text("Use text in message") }
        }
        TextButton(onClick = { recognizer?.cancel(); onClose() }) { Text("Cancel", color = LucidColors.Muted) }
    }
}
