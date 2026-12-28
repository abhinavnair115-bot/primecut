package com.primecut.editor

import android.app.Application
import java.io.File

class PrimeCutApp : Application() {
    lateinit var projectsDir: File
        private set
    lateinit var lutsDir: File
        private set
    lateinit var templatesDir: File
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        projectsDir = File(filesDir, "projects").apply { mkdirs() }
        lutsDir = File(filesDir, "luts").apply { mkdirs() }
        templatesDir = File(filesDir, "templates").apply { mkdirs() }
    }

    companion object {
        lateinit var instance: PrimeCutApp
            private set
    }
}
