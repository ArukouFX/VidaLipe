package io.github.arukoufx.vidalipe.ui

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.arukoufx.vidalipe.R
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Lee la pantalla en voz alta con el lector del teléfono.
 * Solo usa voces en español ya instaladas: las que piden conexión enviarían el texto a internet.
 */
class Speaker(private val context: Context) {
    enum class State { IDLE, SPEAKING, NO_VOICE }

    val state = MutableStateFlow(State.IDLE)
    private var engine: TextToSpeech? = null

    fun speak(texts: List<String>) {
        if (texts.isEmpty()) return
        val ready = engine
        if (ready != null) return start(ready, texts)
        engine = TextToSpeech(context.applicationContext) { status ->
            val created = engine
            if (status == TextToSpeech.SUCCESS && created != null) start(created, texts) else fail()
        }
    }

    private fun start(engine: TextToSpeech, texts: List<String>) {
        val voice = runCatching { engine.voices }.getOrNull().orEmpty().filter(::isUsable).maxByOrNull { it.quality }
        if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) return fail()
        val last = texts.lastIndex.toString()
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) {
                if (id == last) state.compareAndSet(State.SPEAKING, State.IDLE)
            }

            @Deprecated("Lo exige la clase base")
            override fun onError(id: String?) {
                state.compareAndSet(State.SPEAKING, State.IDLE)
            }
        })
        state.value = State.SPEAKING
        texts.forEachIndexed { index, text ->
            engine.speak(text, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, index.toString())
        }
    }

    private fun fail() {
        shutdown()
        state.value = State.NO_VOICE
    }

    fun stop() {
        engine?.stop()
        state.value = State.IDLE
    }

    fun shutdown() {
        engine?.shutdown()
        engine = null
    }

    companion object {
        fun isUsable(voice: android.speech.tts.Voice): Boolean =
            voice.locale.language == "es" && !voice.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in voice.features.orEmpty()
    }
}

/** `null` donde no se ofrece lectura, como en la pantalla de alarma. */
val LocalSpeaker = staticCompositionLocalOf<Speaker?> { null }

private val ReadingKey = SemanticsPropertyKey<Boolean>("LecturaEnVozAlta")

/** Marca lo que se lee en voz alta. */
fun Modifier.readAloud(read: Boolean): Modifier = semantics { this[ReadingKey] = read }

/** Textos de la página en el orden en que se ven, sin botones de navegación. */
internal fun readableTexts(root: SemanticsNode): List<String> {
    val result = mutableListOf<String>()
    fun visit(node: SemanticsNode, inside: Boolean) {
        val mark = node.config.getOrNull(ReadingKey)
        if (mark == false) return
        val reading = inside || mark == true
        if (reading) {
            // Una descripción resume todo lo que tiene adentro, por ejemplo un gráfico.
            val description = node.config.getOrNull(SemanticsProperties.ContentDescription)
            if (description != null) {
                result += description
                return
            }
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { result += it.text }
        }
        node.children.forEach { visit(it, reading) }
    }
    visit(root, false)
    return result.filter { it.isNotBlank() }
}

@Composable
fun ListenButton() {
    val speaker = LocalSpeaker.current ?: return
    val state by speaker.state.collectAsStateWithLifecycle()
    val root = (LocalView.current as? RootForTest)?.semanticsOwner
    val speaking = state == Speaker.State.SPEAKING
    LifecycleResumeEffect(speaker) { onPauseOrDispose { speaker.stop() } }
    TextButton(
        onClick = { if (speaking) speaker.stop() else root?.let { speaker.speak(readableTexts(it.unmergedRootSemanticsNode)) } },
        modifier = Modifier.heightIn(min = 56.dp).readAloud(false),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Icon(painterResource(if (speaking) R.drawable.ic_stop else R.drawable.ic_speak), null, Modifier.size(26.dp))
        Text(stringResource(if (speaking) R.string.listen_stop else R.string.listen), Modifier.padding(start = 6.dp))
    }
    if (state == Speaker.State.NO_VOICE) NoVoiceDialog { speaker.stop() }
}

@Composable
private fun NoVoiceDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.listen_no_voice_title)) },
        text = { Body(stringResource(R.string.listen_no_voice)) },
        confirmButton = {
            TextButton({
                onDismiss()
                runCatching { context.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
            }, Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.listen_settings)) }
        },
        dismissButton = {
            TextButton(onDismiss, Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
fun rememberSpeaker(): Speaker {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.shutdown() } }
    return speaker
}
