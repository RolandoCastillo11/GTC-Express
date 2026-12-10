package com.example.app_tienda_conveniencia

import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.TextView

object StatusStyleHelper {

    fun applyStatusPill(textView: TextView, status: String) {
        val (textColor, bgColor) = when {
            status.equals("Pendiente", ignoreCase = true) ->
                Color.parseColor("#C2410C") to Color.parseColor("#FFEDD5")
            status.equals("En Camino", ignoreCase = true) ->
                Color.parseColor("#1D4ED8") to Color.parseColor("#DBEAFE")
            status.equals("Enviado", ignoreCase = true) ->
                Color.parseColor("#047857") to Color.parseColor("#D1FAE5")
            status.equals("Entregado", ignoreCase = true) ->
                Color.parseColor("#065F46") to Color.parseColor("#A7F3D0")
            status.equals("Cancelado", ignoreCase = true) ->
                Color.parseColor("#B91C1C") to Color.parseColor("#FEE2E2")
            else ->
                Color.parseColor("#374151") to Color.parseColor("#E5E7EB")
        }
        textView.setTextColor(textColor)
        textView.backgroundTintList = ColorStateList.valueOf(bgColor)
    }
}
