package io.github.arukoufx.vidalipe.data

import android.content.Context
import androidx.core.content.edit

/** Ajustes de este teléfono. No forman parte de la copia. */
class Settings(context: Context) {
    private val store = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var softColors: Boolean
        get() = store.getBoolean("soft_colors", false)
        set(value) = store.edit { putBoolean("soft_colors", value) }

    var lockEnabled: Boolean
        get() = store.getBoolean("lock", false)
        set(value) = store.edit { putBoolean("lock", value) }

    /** Día de la última copia, o `null` si nunca se hizo una. */
    var lastBackup: Long?
        get() = store.getLong("last_backup", -1).takeIf { it >= 0 }
        set(value) = store.edit { putLong("last_backup", value ?: -1) }

    var backupSnoozed: Long?
        get() = store.getLong("backup_snoozed", -1).takeIf { it >= 0 }
        set(value) = store.edit { putLong("backup_snoozed", value ?: -1) }

    /** Los textos incluidos en un APK personal se cargan una sola vez. */
    var initialLoaded: Boolean
        get() = store.getBoolean("initial_loaded", false)
        set(value) = store.edit { putBoolean("initial_loaded", value) }

    fun forgetBackups() {
        lastBackup = null
        backupSnoozed = null
    }
}
