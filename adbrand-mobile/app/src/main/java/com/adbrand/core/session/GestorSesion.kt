package com.adbrand.core.session

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import okhttp3.Interceptor

// HU 42: guarda el token de acceso y el de renovación cifrados en el teléfono.
// Es un Singleton porque lo usan el cliente HTTP, el login y el cierre de sesión.
object GestorSesion : AlmacenSesion {

    private const val ARCHIVO = "adbrand_sesion"
    private const val CLAVE_TOKEN = "token_acceso"
    private const val CLAVE_RENOVACION = "token_renovacion"

    @Volatile
    private var preferencias: SharedPreferences? = null

    fun inicializar(contexto: Context) {
        if (preferencias != null) return
        synchronized(this) {
            if (preferencias != null) return
            val app = contexto.applicationContext
            preferencias = try {
                crear(app)
            } catch (error: Exception) {
                // La sesión cifrada no se puede leer con la llave de este teléfono (pasa al reinstalar la app,
                // restaurar un respaldo o cambiar el bloqueo de pantalla en algunos equipos). Antes la app se
                // cerraba al abrirla; ahora se borra esa sesión vieja y el usuario solo vuelve a iniciar sesión.
                android.util.Log.w("GestorSesion", "La sesión guardada no se pudo leer; se borra y se crea una nueva.", error)
                borrarSesionIlegible(app)
                crear(app)
            }
        }
    }

    private fun crear(app: Context): SharedPreferences {
        val claveMaestra = MasterKey.Builder(app)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            app,
            ARCHIVO,
            claveMaestra,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // Borra el archivo de la sesión y la llave maestra del Keystore, para crear ambos de nuevo.
    private fun borrarSesionIlegible(app: Context) {
        app.deleteSharedPreferences(ARCHIVO)
        runCatching {
            java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                .deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)
        }
    }

    private fun prefs(): SharedPreferences = preferencias
        ?: error("GestorSesion.inicializar(context) debe llamarse antes de usar la sesión.")

    override fun guardarSesion(tokenAcceso: String, tokenRenovacion: String?) {
        prefs().edit()
            .putString(CLAVE_TOKEN, tokenAcceso)
            .putString(CLAVE_RENOVACION, tokenRenovacion)
            .apply()
    }

    override fun tokenAcceso(): String? = prefs().getString(CLAVE_TOKEN, null)

    override fun tokenRenovacion(): String? = prefs().getString(CLAVE_RENOVACION, null)

    override fun haySesion(): Boolean = !tokenAcceso().isNullOrBlank()

    override fun limpiar() {
        prefs().edit().clear().apply()
    }

    // Interceptor de OkHttp: agrega "Authorization: Bearer ..." a cada llamada autenticada.
    fun interceptorToken(): Interceptor = Interceptor { cadena ->
        val token = tokenAcceso()
        val peticion = if (token.isNullOrBlank()) {
            cadena.request()
        } else {
            cadena.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        cadena.proceed(peticion)
    }
}
