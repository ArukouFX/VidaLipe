package io.github.arukoufx.vidalipe

import android.app.Application
import io.github.arukoufx.vidalipe.data.Repository
import io.github.arukoufx.vidalipe.data.Settings
import io.github.arukoufx.vidalipe.data.VidaDatabase
import io.github.arukoufx.vidalipe.ocr.ReportReader

class VidaApp : Application() {
    val settings by lazy { Settings(this) }
    val repository by lazy { Repository(this, VidaDatabase.open(this)) }
    val reportReader by lazy { ReportReader(this, repository.photos) }
}
