package com.eliasvoice.app

import android.Manifest
import android.content.pm.PackageManager
import android.media.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    @Volatile private var running = false
    private var worker: Thread? = null
    @Volatile private var pitchNow = 1.28f

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startMonitor(pitchNow)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var pitch by remember { mutableFloatStateOf(1.28f) }
            var active by remember { mutableStateOf(false) }
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFB79CFF), background = Color(0xFF090B12), surface = Color(0xFF151927))) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF090B12)) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Text("ELIAS VOICE", color = Color(0xFFB79CFF), fontSize = 27.sp)
                        Text("VOICE ID  •  BETA 0.1", color = Color.LightGray, fontSize = 12.sp)
                        Column(Modifier.fillMaxWidth().background(Color(0xFF151927), RoundedCornerShape(22.dp)).padding(20.dp)) {
                            Text("PERFIL ÚNICO", color = Color.White, fontSize = 18.sp)
                            Text("Agudo · humano · acento argentino", color = Color(0xFFB8C0D8))
                            Spacer(Modifier.height(18.dp))
                            Text("ALTURA DE VOZ: " + (pitch * 100).roundToInt() + "%", color = Color.White)
                            Slider(value = pitch, onValueChange = {
                                pitch = it
                                pitchNow = it
                                updatePitch(it)
                            }, valueRange = 1.05f..1.55f)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sutil", color = Color.Gray)
                                Text("Más aguda", color = Color.Gray)
                            }
                        }
                        Column(Modifier.fillMaxWidth().background(Color(0xFF151927), RoundedCornerShape(22.dp)).padding(20.dp)) {
                            Text(if (active) "MONITOR ACTIVO" else "MONITOR EN ESPERA", color = if (active) Color(0xFF72E6B2) else Color.White)
                            Text("Hablá al micrófono y escuchá el efecto en tiempo real.", color = Color(0xFFB8C0D8))
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = {
                                if (active) {
                                    stopMonitor()
                                    active = false
                                } else if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    startMonitor(pitch)
                                    active = true
                                } else permission.launch(Manifest.permission.RECORD_AUDIO)
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (active) "DETENER MONITOR" else "ACTIVAR MI VOZ")
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Procesamiento local. No se envía audio a servidores.", color = Color.Gray, fontSize = 12.sp)
                        Text("Beta: el tono se eleva con el motor de audio del dispositivo; el resultado depende del modelo.", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    private fun startMonitor(pitch: Float) {
        if (running) return
        val rate = 44100
        val inputSize = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val outputSize = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (inputSize <= 0 || outputSize <= 0) return
        val input = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, inputSize * 2)
        val output = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(outputSize * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        try {
            output.playbackParams = PlaybackParams().setSpeed(1.0f).setPitch(pitch)
            input.startRecording()
            output.play()
            recorder = input
            player = output
            running = true
            worker = thread(name = "EliasVoiceAudio") {
                val pcm = ShortArray(1024)
                while (running) {
                    val n = input.read(pcm, 0, pcm.size)
                    if (n > 0) output.write(pcm, 0, n)
                }
            }
        } catch (_: Exception) {
            running = false
            try { input.release() } catch (_: Exception) {}
            try { output.release() } catch (_: Exception) {}
        }
    }

    private fun updatePitch(value: Float) {
        try { player?.playbackParams = PlaybackParams().setSpeed(1.0f).setPitch(value) } catch (_: Exception) {}
    }

    private fun stopMonitor() {
        running = false
        try { worker?.join(300) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
        worker = null
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        try { player?.pause(); player?.flush(); player?.release() } catch (_: Exception) {}
        recorder = null
        player = null
    }

    override fun onDestroy() {
        stopMonitor()
        super.onDestroy()
    }
}
