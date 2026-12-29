package com.offlinevoice

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.offlinevoice.engine.AudioPlayer
import com.offlinevoice.engine.SpeechAudio
import com.offlinevoice.engine.TtsEngine
import com.offlinevoice.export.WavExporter
import com.offlinevoice.model.Emotion
import com.offlinevoice.model.TtsSettings
import com.offlinevoice.model.Voice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OfflineVoiceApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfflineVoiceApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val engine = remember { TtsEngine(context.applicationContext) }
    var text by remember { mutableStateOf("Привет! Это автономный синтез речи OfflineVoice.") }
    var voice by remember { mutableStateOf(Voice.IRINA) }
    var emotion by remember { mutableStateOf(Emotion.NEUTRAL) }
    var speed by remember { mutableFloatStateOf(1f) }
    var pitch by remember { mutableFloatStateOf(1f) }
    var liveliness by remember { mutableFloatStateOf(0.667f) }
    var noiseW by remember { mutableFloatStateOf(0.8f) }
    var audio by remember { mutableStateOf<SpeechAudio?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Модели будут установлены из APK при первом запуске.") }
    var savedUri by remember { mutableStateOf<String?>(null) }
    var dark by remember { mutableStateOf(true) }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("OfflineVoice AI") },
                    actions = { TextButton(onClick = { dark = !dark }) { Text(if (dark) "Светлая" else "Тёмная") } }
                )
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
                    label = { Text("Текст для озвучивания") },
                    supportingText = { Text("${text.length} символов") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        clipboard.getText()?.text?.let { text = it }
                    }) { Text("Вставить") }
                    OutlinedButton(onClick = { text = "" }) { Text("Очистить") }
                }

                Text("Голос", style = MaterialTheme.typography.titleMedium)
                Voice.entries.forEach { item ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        RadioButton(selected = voice == item, onClick = { voice = item })
                        Text(item.label)
                    }
                }

                Text("Настроение / интонация", style = MaterialTheme.typography.titleMedium)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Emotion.entries.forEach { item ->
                        FilterChip(
                            selected = emotion == item,
                            onClick = {
                                emotion = item
                                speed = item.speed
                                pitch = item.pitch
                                liveliness = item.noise
                                noiseW = item.noiseW
                            },
                            label = { Text(item.title) }
                        )
                    }
                }

                SettingSlider("Скорость", speed, 0.5f..2f, "×") { speed = it }
                SettingSlider("Высота тона", pitch, 0.75f..1.25f, "×") { pitch = it }
                SettingSlider("Живость интонации", liveliness, 0.1f..1.5f, "") { liveliness = it }
                SettingSlider("Вариативность длительности", noiseW, 0.1f..1.5f, "") { noiseW = it }

                Button(
                    onClick = {
                        if (text.isBlank() || busy) return@Button
                        busy = true
                        status = "Генерация речи…"
                        progress = 0f
                        scope.launch {
                            try {
                                audio = engine.synthesize(
                                    text, voice,
                                    TtsSettings(speed, pitch, liveliness, noiseW, emotion.whisper)
                                )
                                status = "Речь готова. Воспроизведение…"
                                val generated = audio!!
                                AudioPlayer.play(generated) { progress = it }
                                status = "Воспроизведение завершено."
                            } catch (e: Throwable) {
                                status = "Ошибка синтеза: ${e.javaClass.simpleName}: ${e.message ?: "без описания"}"
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && text.isNotBlank()
                ) { Text(if (busy) "Обработка…" else "Озвучить") }

                if (busy) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text(status, style = MaterialTheme.typography.bodySmall)

                Button(
                    onClick = {
                        val generated = audio ?: return@Button
                        scope.launch {
                            try {
                                val uri = withContext(Dispatchers.IO) { WavExporter.save(context, generated) }
                                savedUri = uri
                                status = "WAV сохранён в Music/OfflineVoice"
                            } catch (e: Exception) {
                                status = "Ошибка сохранения: ${e.message}"
                            }
                        }
                    },
                    enabled = audio != null && !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сохранить WAV") }

                OutlinedButton(
                    onClick = {
                        val uri = savedUri ?: return@OutlinedButton
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "audio/wav"
                            putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(uri))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "Поделиться аудио"))
                    },
                    enabled = savedUri != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Поделиться последним WAV") }

                Text(
                    "Работа без интернета. Первый запуск копирует нейросетевые файлы из APK во внутреннее хранилище.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SettingSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    onValue: (Float) -> Unit
) {
    Column {
        Text("$title: ${"%.2f".format(java.util.Locale.US, value)}$suffix")
        Slider(value = value, onValueChange = onValue, valueRange = range)
    }
}
