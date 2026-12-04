package com.example.aterrizar_app.ui.viewmodel

import com.example.aterrizar_app.data.session.UsuarioSesion

data class AuthUiState(
    val inicializando: Boolean = true,
    val cargando: Boolean = false,
    val usuario: UsuarioSesion? = null,
    val error: String? = null
)
