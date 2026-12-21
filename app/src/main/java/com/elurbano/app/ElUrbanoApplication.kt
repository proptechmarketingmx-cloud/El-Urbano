package com.elurbano.app

import android.app.Application
import com.elurbano.app.data.RouteCatalogLoader
import com.google.firebase.FirebaseApp
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Clase Application de El Urbano para centralizar inicializaciones globales
 * (OSMDroid, Firebase y precarga del catálogo en Dispatchers.IO).
 */
class ElUrbanoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        configureOsmdroid()
        initializeFirebaseSafely()
        RouteCatalogLoader.getInstance(this).preload()
    }

    private fun configureOsmdroid() {
        val config = Configuration.getInstance()
        config.load(this, getSharedPreferences(OSMDROID_PREFS_NAME, MODE_PRIVATE))
        config.userAgentValue = packageName
        val basePath = File(cacheDir, "osmdroid").apply { mkdirs() }
        val tileCache = File(basePath, "tiles").apply { mkdirs() }
        config.osmdroidBasePath = basePath
        config.osmdroidTileCache = tileCache
    }

    private fun initializeFirebaseSafely() {
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
    }

    private companion object {
        const val OSMDROID_PREFS_NAME = "osmdroid_prefs"
    }
}
