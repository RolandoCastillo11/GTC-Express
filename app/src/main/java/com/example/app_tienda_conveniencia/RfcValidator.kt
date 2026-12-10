package com.example.app_tienda_conveniencia

import java.time.LocalDate
import kotlin.random.Random

data class RfcValidationResult(
    val isValid: Boolean,
    val message: String,
    val tipoPersona: String = ""
)

object RfcValidator {

    private val RFC_FISICA_REGEX = Regex("^[A-ZÑ&]{4}\\d{6}[A-Z0-9]{3}$")
    private val RFC_MORAL_REGEX = Regex("^[A-ZÑ&]{3}\\d{6}[A-Z0-9]{3}$")
    private const val SAT_CHARSET = "0123456789ABCDEFGHIJKLMN&OPQRSTUVWXYZ Ñ"

    fun validate(rfcInput: String, curp: String? = null): RfcValidationResult {
        val rfc = rfcInput.trim().uppercase()
        if (rfc.isEmpty()) {
            return RfcValidationResult(false, "Ingresa un RFC para verificar.")
        }

        val isFisica = RFC_FISICA_REGEX.matches(rfc)
        val isMoral = RFC_MORAL_REGEX.matches(rfc)
        if (!isFisica && !isMoral) {
            return RfcValidationResult(
                false,
                "Formato inválido. Debe tener 13 caracteres (Persona Física) o 12 (Persona Moral) con fecha y homoclave."
            )
        }

        // Validar fecha YYMMDD
        val dateStart = if (isFisica) 4 else 3
        val yy = rfc.substring(dateStart, dateStart + 2).toIntOrNull() ?: return RfcValidationResult(false, "Año inválido en el RFC.")
        val mm = rfc.substring(dateStart + 2, dateStart + 4).toIntOrNull() ?: return RfcValidationResult(false, "Mes inválido en el RFC.")
        val dd = rfc.substring(dateStart + 4, dateStart + 6).toIntOrNull() ?: return RfcValidationResult(false, "Día inválido en el RFC.")

        if (mm !in 1..12 || dd !in 1..31) {
            return RfcValidationResult(false, "Fecha de nacimiento/constitución inválida en el RFC.")
        }

        val fullYear = if (yy <= 30) 2000 + yy else 1900 + yy
        try {
            LocalDate.of(fullYear, mm, dd)
        } catch (_: Exception) {
            return RfcValidationResult(false, "La fecha ($dd/$mm/$yy) no corresponde a un día calendario válido.")
        }

        // Cruce de identidad con CURP (si existe y es Persona Física)
        val cleanCurp = curp?.trim()?.uppercase().orEmpty()
        if (isFisica && cleanCurp.length == 18) {
            if (rfc.substring(0, 10) != cleanCurp.substring(0, 10)) {
                return RfcValidationResult(
                    false,
                    "Los primeros 10 caracteres del RFC no coinciden con tu CURP (${cleanCurp.substring(0, 10)})."
                )
            }
        }

        // Verificar dígito verificador SAT (Módulo 11) como validación informativa/estricta
        val checkChar = computeSatCheckDigit(rfc)
        val tipo = if (isFisica) "Persona Física" else "Persona Moral"
        val digitInfo = if (checkChar == null || checkChar == rfc.last()) {
            "Dígito verificador SAT válido."
        } else {
            "Estructura y fecha válidas (dígito SAT esperado: $checkChar)."
        }

        return RfcValidationResult(
            isValid = true,
            message = "RFC válido ($tipo). $digitInfo",
            tipoPersona = tipo
        )
    }

    private fun computeSatCheckDigit(rfc: String): Char? {
        val normalized = if (rfc.length == 12) " $rfc" else rfc
        if (normalized.length != 13) return null
        var sum = 0
        for (i in 0 until 12) {
            val idx = SAT_CHARSET.indexOf(normalized[i])
            if (idx < 0) return null
            sum += idx * (13 - i)
        }
        val mod = sum % 11
        return when {
            mod == 0 -> '0'
            11 - mod == 10 -> 'A'
            else -> ('0' + (11 - mod))
        }
    }

    fun generateVerificationCode(): String {
        return Random.nextInt(100000, 999999).toString()
    }
}
