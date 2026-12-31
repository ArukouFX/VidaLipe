package io.github.arukoufx.vidalipe.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import io.github.arukoufx.vidalipe.core.LockRules

/**
 * Bloqueo con la huella, el PIN o el patrón del teléfono. La app no crea una clave propia:
 * así no hay otra que olvidar y no guarda ningún secreto.
 */
private fun keyguard(context: Context) = context.getSystemService(KeyguardManager::class.java)

@Composable
private fun rememberUnlock(onSuccess: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) onSuccess()
    }
    val title = stringResource(R.string.lock_prompt)
    return {
        // Muestra la huella si está configurada y, si no, la clave del teléfono.
        @Suppress("DEPRECATION")
        val intent: Intent? = keyguard(context).createConfirmDeviceCredentialIntent(title, null)
        // Sin clave en el teléfono no hay con qué bloquear: se abre, para no dejar a nadie sin sus datos.
        if (intent == null) onSuccess() else runCatching { launcher.launch(intent) }
    }
}

/** Muestra [content] solo si la app está desbloqueada. Lo escrito a medias se conserva. */
@Composable
fun LockGate(viewModel: AppViewModel, content: @Composable () -> Unit) {
    val enabled by viewModel.lockEnabled.collectAsStateWithLifecycle()
    val locked by viewModel.locked.collectAsStateWithLifecycle()
    val holder = rememberSaveableStateHolder()
    val activity = LocalActivity.current
    var leftAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(enabled) {
        // Oculta también la miniatura en la lista de apps recientes.
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        if (enabled) activity?.window?.addFlags(flag) else activity?.window?.clearFlags(flag)
    }
    LifecycleStartEffect(enabled) {
        if (enabled && leftAt > 0 && LockRules.mustLock(leftAt, SystemClock.elapsedRealtime())) viewModel.locked.value = true
        onStopOrDispose { leftAt = SystemClock.elapsedRealtime() }
    }
    if (enabled && locked) LockScreen { viewModel.locked.value = false }
    else holder.SaveableStateProvider("app") { content() }
}

@Composable
private fun LockScreen(onUnlocked: () -> Unit) {
    val unlock = rememberUnlock(onUnlocked)
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!asked) {
            asked = true
            unlock()
        }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding()) {
            Page(stringResource(R.string.lock_locked), null, R.drawable.ic_lock) {
                Body(stringResource(R.string.lock_locked_text))
                MainButton(stringResource(R.string.lock_unlock), icon = R.drawable.ic_lock, onClick = unlock)
            }
        }
    }
}

@Composable
fun LockSettingsScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val enabled by viewModel.lockEnabled.collectAsStateWithLifecycle()
    var noScreenLock by rememberSaveable { mutableStateOf(false) }
    // Se confirma la identidad tanto para encenderlo como para apagarlo.
    val change = rememberUnlock { viewModel.setLockEnabled(!enabled) }
    val select = { value: Boolean ->
        noScreenLock = value && !keyguard(context).isDeviceSecure
        if (value != enabled && !noScreenLock) change()
    }
    Page(stringResource(R.string.lock_title), onBack, R.drawable.ic_lock) {
        Body(stringResource(R.string.lock_text))
        Column(Modifier.selectableGroup()) {
            ChoiceRow(stringResource(R.string.lock_off), selected = !enabled) { select(false) }
            ChoiceRow(stringResource(R.string.lock_on), stringResource(R.string.lock_on_detail), enabled) { select(true) }
        }
        if (noScreenLock) ErrorText(stringResource(R.string.lock_no_screen_lock))
        Callout(stringResource(R.string.lock_warning_title)) { Body(stringResource(R.string.lock_warning)) }
        Note(stringResource(R.string.lock_screenshots))
    }
}
