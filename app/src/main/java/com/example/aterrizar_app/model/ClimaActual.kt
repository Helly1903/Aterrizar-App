package com.example.aterrizar_app.model

data class ClimaActual(
    val temperatura: Double,
    val sensacionTermica: Double,
    val humedad: Int,
    val velocidadViento: Double,
    val codigoTiempo: Int,
    val horaConsulta: String
)
