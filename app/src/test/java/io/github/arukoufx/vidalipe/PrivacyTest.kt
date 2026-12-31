package io.github.arukoufx.vidalipe

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Protege las reglas fijas de privacidad. Lee el manifiesto final, con lo que agregan las bibliotecas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyTest {
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()

    @Test fun `solo declara los permisos previstos y ninguno de red`() {
        val requested = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toSet()
        val expected = setOf(
            "POST_NOTIFICATIONS", "USE_EXACT_ALARM", "SCHEDULE_EXACT_ALARM", "USE_FULL_SCREEN_INTENT", "VIBRATE",
            "RECEIVE_BOOT_COMPLETED", "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_MEDIA_PLAYBACK",
        ).map { "android.permission.$it" } + "${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        assertEquals(emptySet<String>(), requested - expected.toSet())
        assertFalse("android.permission.INTERNET" in requested)
    }

    @Test fun `la copia automatica de Android esta desactivada`() {
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
