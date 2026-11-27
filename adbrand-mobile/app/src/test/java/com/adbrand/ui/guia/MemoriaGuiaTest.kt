package com.adbrand.ui.guia

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// La guía del robot se recuerda por cuenta: una cuenta nueva en el mismo celular también la ve.
class MemoriaGuiaTest {

    private fun jwt(payload: String): String {
        val codificar = { texto: String -> Base64.getUrlEncoder().withoutPadding().encodeToString(texto.toByteArray()) }
        return codificar("{\"alg\":\"HS256\"}") + "." + codificar(payload) + ".firma"
    }

    @Test
    fun cadaCuentaTieneSuPropiaClave() {
        assertEquals("vista_15", MemoriaGuia.claveDeCuenta(jwt("{\"sub\":\"15\",\"correo\":\"a@b.pe\"}")))
        assertEquals("vista_22", MemoriaGuia.claveDeCuenta(jwt("{\"sub\":\"22\"}")))
    }

    @Test
    fun sinTokenOTokenRaroUsaLaClaveGeneral() {
        assertEquals("vista", MemoriaGuia.claveDeCuenta(null))
        assertEquals("vista", MemoriaGuia.claveDeCuenta("no-es-un-jwt"))
        assertNull(MemoriaGuia.cuentaDelToken("a.%%%.c"))
    }
}
