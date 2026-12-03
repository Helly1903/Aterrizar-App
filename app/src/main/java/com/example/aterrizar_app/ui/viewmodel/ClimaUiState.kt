package com.example.aterrizar_app.ui.viewmodel

import com.example.aterrizar_app.model.ClimaActual

data class ClimaUiState(
    val destinoId: Int? = null,
    val clima: ClimaActual? = null,
    val cargando: Boolean = false,
    val error: String? = null
)
