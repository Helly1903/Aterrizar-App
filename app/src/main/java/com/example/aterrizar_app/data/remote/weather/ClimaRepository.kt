package com.example.aterrizar_app.data.remote.weather

import com.example.aterrizar_app.model.ClimaActual

class ClimaRepository(
    private val api: ClimaApiService
) {
    suspend fun obtenerClima(destinoId: Int): ClimaActual? {
        val coordenadas = coordenadasPorDestino[destinoId] ?: return null
        return api.obtenerClimaActual(
            latitud = coordenadas.latitud,
            longitud = coordenadas.longitud
        ).actual?.toModel()
    }
}
