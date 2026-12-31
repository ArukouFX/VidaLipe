package io.github.arukoufx.vidalipe.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.arukoufx.vidalipe.AppViewModel
import io.github.arukoufx.vidalipe.R
import java.time.LocalDate

@Composable
fun SummaryScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) viewModel.savePdf(uri)
    }
    val title = stringResource(R.string.pdf_menu)
    Page(title, onBack, R.drawable.ic_pdf) {
        Body(stringResource(R.string.pdf_includes))
        Panel {
            CardTitle(R.drawable.ic_lock, stringResource(R.string.pdf_private_title))
            Body(stringResource(R.string.pdf_private))
        }
        MainButton(stringResource(R.string.pdf_share), icon = R.drawable.ic_share) {
            viewModel.sharePdf { uri ->
                val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                // Con ClipData, el permiso de lectura llega también a la vista previa del sistema.
                send.clipData = android.content.ClipData.newRawUri(title, uri)
                runCatching { context.startActivity(Intent.createChooser(send, title)) }
            }
        }
        OtherButton(stringResource(R.string.pdf_save), icon = R.drawable.ic_save) {
            save.launch("VidaLipe-resumen-${LocalDate.now()}.pdf")
        }
    }
}
