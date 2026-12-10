package com.example.app_tienda_conveniencia

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object FacturaGenerator {

    fun generarFacturaPdf(context: Context, order: Venta, productList: List<Product>, rfcCliente: String): Uri? {
        val pdfDocument = PdfDocument()
        val pageWidth = 420
        val pageHeight = maxOf(620, 360 + (order.detalles.size * 22))
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val emeraldColor = Color.parseColor("#059669")
        val emeraldDarkColor = Color.parseColor("#065F46")
        val emeraldTintColor = Color.parseColor("#ECFDF5")
        val textPrimary = Color.parseColor("#111827")
        val textSecondary = Color.parseColor("#4B5563")
        val borderColor = Color.parseColor("#D1D5DB")

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Encabezado verde esmeralda
        paint.color = emeraldColor
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, paint)

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.isFakeBoldText = true
        paint.textSize = 18f
        canvas.drawText("GTC - Tienda de Conveniencia", pageWidth / 2f, 30f, paint)

        paint.isFakeBoldText = false
        paint.textSize = 11f
        canvas.drawText("COMPROBANTE FISCAL DIGITAL (CFDI 4.0)", pageWidth / 2f, 48f, paint)

        paint.textSize = 10f
        canvas.drawText("Factura del Pedido #${order.id_venta}", pageWidth / 2f, 64f, paint)

        var yPosition = 96f

        // Bloque Emisor
        paint.textAlign = Paint.Align.LEFT
        paint.color = emeraldDarkColor
        paint.isFakeBoldText = true
        paint.textSize = 10.5f
        canvas.drawText("DATOS DEL EMISOR", 20f, yPosition, paint)
        yPosition += 15f

        paint.isFakeBoldText = false
        paint.color = textSecondary
        paint.textSize = 9.5f
        val folioSuffix = rfcCliente.trim().uppercase().take(4).ifEmpty { "GTC0" }
        canvas.drawText("RFC Emisor: GTC240101AB1  |  Régimen: 601 - General de Ley PM", 20f, yPosition, paint)
        yPosition += 14f
        canvas.drawText("Lugar de Expedición: Tampico, Tamaulipas (C.P. 89000)", 20f, yPosition, paint)
        yPosition += 14f
        canvas.drawText("Uso CFDI: G03 - Gastos en general  |  Folio Fiscal: GTC-${order.id_venta}-$folioSuffix", 20f, yPosition, paint)
        yPosition += 12f

        paint.color = borderColor
        canvas.drawLine(20f, yPosition, pageWidth - 20f, yPosition, paint)
        yPosition += 18f

        // Bloque Receptor
        val cleanAddress = AddressUtils.stripCoords(order.clienteDireccion).ifBlank { "Tampico, Tamaulipas" }
        val shortAddress = if (cleanAddress.length > 56) cleanAddress.substring(0, 53) + "..." else cleanAddress
        val paymentMethod = order.metodoPago
            ?: AddressUtils.extractPaymentMethod(order.clienteDireccion)
            ?: "Efectivo"

        paint.color = emeraldDarkColor
        paint.isFakeBoldText = true
        paint.textSize = 10.5f
        canvas.drawText("DATOS DEL RECEPTOR", 20f, yPosition, paint)
        yPosition += 15f

        paint.isFakeBoldText = false
        paint.color = textPrimary
        paint.textSize = 10f
        canvas.drawText("Fecha de emisión: ${order.fecha?.substringBefore("T").orEmpty()}", 20f, yPosition, paint)
        yPosition += 15f
        canvas.drawText("Cliente: ${order.clienteNombre ?: "Consumidor Final"}", 20f, yPosition, paint)
        yPosition += 15f
        canvas.drawText("RFC Receptor: $rfcCliente  |  Pago: $paymentMethod", 20f, yPosition, paint)
        yPosition += 15f
        canvas.drawText("Dirección: $shortAddress", 20f, yPosition, paint)
        yPosition += 22f

        // Encabezado de tabla con fondo esmeralda claro
        paint.color = emeraldTintColor
        canvas.drawRect(18f, yPosition - 14f, pageWidth - 18f, yPosition + 7f, paint)

        paint.color = emeraldDarkColor
        paint.isFakeBoldText = true
        paint.textSize = 10f
        canvas.drawText("Cant.", 22f, yPosition, paint)
        canvas.drawText("Descripción", 60f, yPosition, paint)
        canvas.drawText("P. Unit.", 268f, yPosition, paint)
        canvas.drawText("Subtotal", 342f, yPosition, paint)
        yPosition += 22f

        // Conceptos
        paint.isFakeBoldText = false
        paint.color = textPrimary
        paint.textSize = 9.8f
        for (detalle in order.detalles) {
            val productName = productList.find { it.id_producto == detalle.id_producto }?.nombre ?: "Producto #${detalle.id_producto}"
            val shortName = if (productName.length > 30) productName.substring(0, 27) + "..." else productName

            canvas.drawText(detalle.cantidad.toString(), 24f, yPosition, paint)
            canvas.drawText(shortName, 60f, yPosition, paint)
            canvas.drawText(String.format(Locale.getDefault(), "$%.2f", detalle.precio_unitario), 268f, yPosition, paint)
            canvas.drawText(String.format(Locale.getDefault(), "$%.2f", detalle.subtotal), 342f, yPosition, paint)
            yPosition += 22f
        }

        yPosition += 6f
        paint.color = borderColor
        canvas.drawLine(20f, yPosition, pageWidth - 20f, yPosition, paint)
        yPosition += 20f

        // Totales
        val envio = order.costoEnvio ?: (order.total - order.subtotal - order.iva).coerceAtLeast(0.0)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = textPrimary
        paint.textSize = 10.5f
        canvas.drawText("Subtotal: ${String.format(Locale.getDefault(), "$%.2f", order.subtotal)}", pageWidth - 20f, yPosition, paint)
        yPosition += 17f
        canvas.drawText("IVA (16%): ${String.format(Locale.getDefault(), "$%.2f", order.iva)}", pageWidth - 20f, yPosition, paint)
        yPosition += 17f
        if (envio >= 0.5) {
            canvas.drawText("Envío: ${String.format(Locale.getDefault(), "$%.2f", envio)}", pageWidth - 20f, yPosition, paint)
            yPosition += 17f
        }
        paint.isFakeBoldText = true
        paint.color = emeraldColor
        paint.textSize = 14f
        canvas.drawText("TOTAL: ${String.format(Locale.getDefault(), "$%.2f", order.total)}", pageWidth - 20f, yPosition, paint)

        // Pie de página
        paint.isFakeBoldText = false
        paint.color = textSecondary
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 9f
        canvas.drawText("Este documento es una representación impresa de un CFDI.", pageWidth / 2f, pageHeight - 24f, paint)

        pdfDocument.finishPage(page)

        var resultUri: Uri? = null
        try {
            val fileName = "Factura_GTC_Pedido_${order.id_venta}.pdf"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { outputStream ->
                        pdfDocument.writeTo(outputStream)
                        resultUri = uri
                    }
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { outputStream ->
                    pdfDocument.writeTo(outputStream)
                    resultUri = Uri.fromFile(file)
                }
            }
        } catch (e: Exception) {
            Log.e("FacturaGenerator", "Error generando el PDF", e)
            resultUri = null
        } finally {
            pdfDocument.close()
        }

        return resultUri
    }
}
