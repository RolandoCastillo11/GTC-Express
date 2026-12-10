package com.example.app_tienda_conveniencia

import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.views.MapView

object OsmMapHelper {

    fun setupMapView(mapView: MapView) {
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.isTilesScaledToDpi = true
        mapView.maxZoomLevel = 19.0
    }
}
