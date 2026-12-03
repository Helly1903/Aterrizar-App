package com.example.aterrizar_app.data.remote.repository

import com.example.aterrizar_app.data.remote.ReservaRemotaDto
import com.example.aterrizar_app.data.remote.ReservasApiService
import com.example.aterrizar_app.data.remote.toDto
import com.example.aterrizar_app.model.ReservaRemota

class ReservasRemotasRepository(
    private val api: ReservasApiService
) {
    suspend fun obtenerReservas(): List<ReservaRemota> =
        api.obtenerReservas().mapNotNull { it.toModel() }

    suspend fun crearReserva(reserva: ReservaRemota): ReservaRemota =
        api.crearReserva(reserva.toDto().sinId()).toModel()
            ?: error("MockAPI no devolvió el identificador de la reserva.")

    suspend fun actualizarReserva(reserva: ReservaRemota) {
        api.actualizarReserva(reserva.id, reserva.toDto())
    }

    suspend fun eliminarReserva(id: String) {
        val response = api.eliminarReserva(id)
        check(response.isSuccessful) { "No se pudo eliminar la reserva (${response.code()})." }
    }
}

private fun ReservaRemotaDto.sinId() = copy(id = null)
