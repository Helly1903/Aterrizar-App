package com.example.aterrizar_app.data.remote

import retrofit2.Response
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ReservasApiService {
    @GET("reservas")
    suspend fun obtenerReservas(): List<ReservaRemotaDto>

    @POST("reservas")
    suspend fun crearReserva(@Body reserva: ReservaRemotaDto): ReservaRemotaDto

    @PUT("reservas/{id}")
    suspend fun actualizarReserva(
        @Path("id") id: String,
        @Body reserva: ReservaRemotaDto
    ): ReservaRemotaDto

    @DELETE("reservas/{id}")
    suspend fun eliminarReserva(@Path("id") id: String): Response<ResponseBody>
}
