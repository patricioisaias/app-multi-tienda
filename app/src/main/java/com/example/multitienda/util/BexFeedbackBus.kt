package com.example.multitienda.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class FeedbackMensaje(
    val texto: String,
    val esError: Boolean = false
)

/**
 * Bus centralizado de feedback visual (Snackbar) + háptico para toda la app.
 * Permite mostrar confirmaciones claras incluso inmediatamente después de
 * navegar hacia atrás tras guardar, editar o eliminar un registro.
 */
object BexFeedbackBus {
    private val _eventos = MutableSharedFlow<FeedbackMensaje>(extraBufferCapacity = 4)
    val eventos: SharedFlow<FeedbackMensaje> = _eventos.asSharedFlow()

    fun mostrarExito(texto: String) {
        _eventos.tryEmit(FeedbackMensaje(texto = texto, esError = false))
    }

    fun mostrarError(texto: String) {
        _eventos.tryEmit(FeedbackMensaje(texto = texto, esError = true))
    }
}
