package app.seraphimvision

import android.app.Application
import app.seraphimvision.data.LibraryStore
import app.seraphimvision.data.PdfRepository
import app.seraphimvision.data.SeraphimApi

/** Contenedor de dependencias simple (MVP, sin framework de inyección). */
class SeraphimApp : Application() {
    lateinit var api: SeraphimApi
        private set
    lateinit var library: LibraryStore
        private set
    lateinit var pdfs: PdfRepository
        private set

    override fun onCreate() {
        super.onCreate()
        api = SeraphimApi()
        library = LibraryStore(this)
        pdfs = PdfRepository(this, api)
    }
}
