package com.example.app_tienda_conveniencia

// Clase sellada que representa los posibles resultados de un intento de login.
// Esto nos permite manejar los errores de forma explícita y robusta.
sealed class LoginResult {
    // El login fue exitoso. El 'data' puede ser un User o un Empleado.
    data class Success(val data: Any) : LoginResult()

    // La conexión a la BD fue exitosa, pero las credenciales no son válidas.
    object InvalidCredentials : LoginResult()

    // No se pudo conectar a la base de datos.
    data class ConnectionError(val message: String) : LoginResult()
}
