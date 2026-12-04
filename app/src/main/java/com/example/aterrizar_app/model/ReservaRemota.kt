package com.example.aterrizar_app.model

data class ReservaRemota(
    val id: String,
    val destinoId: Int,
    val nombre: String,
    val correo: String,
    val adultos: Int,
    val ninos: Int,
    val plan: String,
    val total: Int,
    val fechaViaje: String,
    val notas: String,
    val usuarioId: String = ""
)
