package com.example.app_tienda_conveniencia

import android.app.Application

class MainApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Inicializar el SessionManager una única vez para toda la aplicación.
        SessionManager.init(this)

        // Configurar osmdroid usando cacheDir para evitar permisos externos en Android 15/16
        val osmConfig = org.osmdroid.config.Configuration.getInstance()
        osmConfig.userAgentValue = "GTCTiendaConveniencia/1.0 (Android; Tampico)"
        val osmBase = java.io.File(cacheDir, "osmdroid_osm")
        val osmTiles = java.io.File(osmBase, "tiles")
        osmTiles.mkdirs()
        osmConfig.osmdroidBasePath = osmBase
        osmConfig.osmdroidTileCache = osmTiles
    }
}