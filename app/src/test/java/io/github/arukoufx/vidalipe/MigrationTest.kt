package io.github.arukoufx.vidalipe

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.github.arukoufx.vidalipe.data.VidaDatabase
import io.github.arukoufx.vidalipe.data.WaterEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Actualizar la app no debe perder datos. Al abrir, Room compara la base migrada con el esquema actual. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    private val app = ApplicationProvider.getApplicationContext<VidaApp>()

    @Test fun `la version 1 pasa a la actual con sus datos`() = migrate(1)

    @Test fun `la version 2 pasa a la actual con sus datos`() = migrate(2)

    @Test fun `la version 3 pasa a la actual con sus datos`() = migrate(3)

    private fun migrate(version: Int) = runBlocking {
        val schema = JSONObject(File("schemas/${VidaDatabase::class.java.name}/$version.json").readText()).getJSONObject("database")
        val file = app.getDatabasePath("vidalipe.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL("INSERT INTO measurement (epochDay, weightKg) VALUES (20000, 70.5)")
            db.execSQL("INSERT INTO sleep (wakeDay, asleep, awake) VALUES (20000, 1380, 420)")
            db.version = version
        }
        val database = VidaDatabase.open(app)
        val dao = database.dao()
        assertEquals(70.5, dao.measurements().first().single().weightKg)
        assertEquals(1, dao.sleep().first().size)
        dao.save(WaterEntity(20_000, 250))
        assertEquals(250, dao.waterOn(20_000))
        database.close()
    }
}
