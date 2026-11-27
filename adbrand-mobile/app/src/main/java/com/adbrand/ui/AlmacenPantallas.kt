package com.adbrand.ui

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

// Guarda los ViewModel de las pantallas con procesos largos de IA (Crear anuncio y Kit de marca) fuera de la
// navegación. Así, si el dueño va a Inicio, Cuenta o cualquier otra pantalla y vuelve, encuentra todo como lo dejó
// (y un pedido a la IA en curso no se corta). Se limpia al llegar al inicio de sesión, para que otra cuenta no vea
// lo de la anterior.
object AlmacenPantallas : ViewModelStoreOwner {

    override val viewModelStore: ViewModelStore = ViewModelStore()

    fun limpiar() {
        viewModelStore.clear()
    }
}
