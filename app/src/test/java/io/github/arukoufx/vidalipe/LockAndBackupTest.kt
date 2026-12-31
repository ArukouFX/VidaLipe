package io.github.arukoufx.vidalipe

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.arukoufx.vidalipe.core.Sex
import io.github.arukoufx.vidalipe.data.MeasurementEntity
import io.github.arukoufx.vidalipe.data.ProfileEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w360dp-h800dp-xhdpi")
class LockAndBackupTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()
    private val today = LocalDate.now().toEpochDay()

    private fun fill(firstDay: Long) = runBlocking {
        app.repository.dao.insert(MeasurementEntity(epochDay = firstDay, weightKg = 70.0))
        app.repository.dao.save(
            ProfileEntity(recordedAge = 40, recordedAgeDay = firstDay, sex = Sex.FEMALE, heightCm = 160.0, conditions = emptySet()),
        )
    }

    private fun exists(text: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().isNotEmpty()
    private fun wait(text: String) = rule.waitUntil(5_000) { exists(text) }

    private fun shot(name: String) {
        File("build/capturas").mkdirs()
        File("build/capturas/$name.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun `bloqueada no muestra datos hasta confirmar la identidad`() {
        fill(today)
        shadowOf(app.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(true)
        app.settings.lockEnabled = true
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            wait("Desbloquear")
            shot("43-bloqueo")
            rule.onNodeWithText("Próxima comida").assertDoesNotExist()
            scenario.onActivity { activity ->
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                val request = shadowOf(activity).nextStartedActivityForResult
                shadowOf(activity).receiveResult(request.intent, Activity.RESULT_CANCELED, Intent())
            }
            rule.waitForIdle()
            rule.onNodeWithText("Próxima comida").assertDoesNotExist()

            rule.onNodeWithText("Desbloquear").performClick()
            scenario.onActivity { activity ->
                val request = shadowOf(activity).nextStartedActivityForResult
                shadowOf(activity).receiveResult(request.intent, Activity.RESULT_OK, Intent())
            }
            wait("Próxima comida")
        }
    }

    @Test fun `si el telefono ya no tiene clave, la app abre para no perder los datos`() {
        fill(today)
        app.settings.lockEnabled = true
        ActivityScenario.launch(MainActivity::class.java).use { wait("Próxima comida") }
    }

    @Test fun `tras un mes sin copia lo recuerda y se puede posponer`() {
        fill(today - 30)
        ActivityScenario.launch(MainActivity::class.java).use {
            wait("Guarda una copia")
            shot("44-copia")
            rule.onNodeWithText("Recordar en una semana").performClick()
            rule.waitUntil(5_000) { !exists("Guarda una copia") }
            assertEquals(today, app.settings.backupSnoozed)
        }
    }
}
