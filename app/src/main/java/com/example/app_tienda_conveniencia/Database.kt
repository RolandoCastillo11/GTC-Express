package com.example.app_tienda_conveniencia

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object Database {
    // URL del proyecto
    const val SUPABASE_URL = "https://sxgnsgbdbvvqwsqmsald.supabase.co"
    
    // Clave anónima pública
    const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InN4Z25zZ2JkYnZ2cXdzcW1zYWxkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI4NjYzNTcsImV4cCI6MjEwODQ0MjM1N30.uFthRUujCZ122F5j6wpbxSSJElIg6L62FPmFLuhNh8E"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_ANON_KEY
    ) {
        install(Postgrest)
        
        // CORRECCIÓN: Ignorar keys desconocidos que devuelve Supabase (ej: 'password')
        defaultSerializer = KotlinXSerializer(Json { ignoreUnknownKeys = true })
    }

    private val _connectionError = MutableLiveData<String?>()
    val connectionError: LiveData<String?> = _connectionError

    fun setConnectionError(error: String?) {
        _connectionError.postValue(error)
    }
}