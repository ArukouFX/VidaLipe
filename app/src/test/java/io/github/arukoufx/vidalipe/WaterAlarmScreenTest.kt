package io.github.arukoufx.vidalipe

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.arukoufx.vidalipe.reminders.WaterAlarmActivity
import io.github.arukoufx.vidalipe.reminders.WaterAlarmService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w360dp-h800dp-xhdpi")
class WaterAlarmScreenTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()

    @After fun stop() {
        WaterAlarmService.ringing.value = false
    }

    @Test fun `la pantalla de alarma muestra la cantidad y permite detenerla`() {
        WaterAlarmService.ringing.value = true
        val intent = Intent(app, WaterAlarmActivity::class.java).putExtra(WaterAlarmService.EXTRA_DOSE, 230)
        ActivityScenario.launch<WaterAlarmActivity>(intent).use {
            rule.onNodeWithText("En cada alarma: unos 230 ml").assertExists()
            File("build/capturas").mkdirs()
            File("build/capturas/16-alarma.png").outputStream().use { out ->
                rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            rule.onNodeWithText("Detener").performClick()
            assertEquals(WaterAlarmService.ACTION_STOP, shadowOf(app).nextStartedService.action)
        }
    }
}
