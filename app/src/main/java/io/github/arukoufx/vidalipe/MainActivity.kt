package io.github.arukoufx.vidalipe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.arukoufx.vidalipe.ui.AppRoot
import io.github.arukoufx.vidalipe.ui.LockGate
import io.github.arukoufx.vidalipe.ui.VidaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels {
        viewModelFactory { initializer { AppViewModel(application) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val soft by viewModel.softColors.collectAsStateWithLifecycle()
            LaunchedEffect(soft) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (soft) SystemBarStyle.light(transparent, transparent) else SystemBarStyle.dark(transparent)
                enableEdgeToEdge(style, style)
            }
            VidaTheme(soft) { LockGate(viewModel) { AppRoot(viewModel) } }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
    }
}
