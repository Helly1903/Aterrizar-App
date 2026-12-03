package com.example.aterrizar_app.ui.viewmodel

import com.example.aterrizar_app.model.ReservaRemota

data class ReservasRemotasUiState(
    val reservas: List<ReservaRemota> = emptyList(),
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: String? = null,
    val mensajeExito: String? = null
)
