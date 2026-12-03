package com.example.aterrizar_app.data.remote.weather

import com.example.aterrizar_app.model.ClimaActual
import com.google.gson.annotations.SerializedName

data class ClimaRespuestaDto(
    @SerializedName("current") val actual: ClimaActualDto?
)

data class ClimaActualDto(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Int?,
    @SerializedName("apparent_temperature") val sensacionTermica: Double?,
    @SerializedName("weather_code") val codigoTiempo: Int?,
    @SerializedName("wind_speed_10m") val velocidadViento: Double?,
    @SerializedName("time") val horaConsulta: String?
) {
    fun toModel(): ClimaActual? {
        return ClimaActual(
            temperatura = temperatura ?: return null,
            sensacionTermica = sensacionTermica ?: return null,
            humedad = humedad ?: return null,
            velocidadViento = velocidadViento ?: return null,
            codigoTiempo = codigoTiempo ?: return null,
            horaConsulta = horaConsulta.orEmpty()
        )
    }
}
