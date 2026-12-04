package com.example.aterrizar_app.data.remote

import com.example.aterrizar_app.model.ReservaRemota
import com.google.gson.annotations.SerializedName

data class ReservaRemotaDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("destinoId") val destinoId: Int? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("adultos") val adultos: Int? = null,
    @SerializedName("ninos") val ninos: Int? = null,
    @SerializedName("plan") val plan: String? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("fechaViaje") val fechaViaje: String? = null,
    @SerializedName("notas") val notas: String? = null,
    @SerializedName("usuarioId") val usuarioId: String? = null
) {
    fun toModel(): ReservaRemota? {
        val idValido = id ?: return null
        val destinoValido = destinoId ?: return null
        val nombreValido = nombre?.takeIf { it.isNotBlank() } ?: return null
        val correoValido = correo?.takeIf { it.isNotBlank() } ?: return null

        return ReservaRemota(
            id = idValido,
            destinoId = destinoValido,
            nombre = nombreValido,
            correo = correoValido,
            adultos = adultos ?: 1,
            ninos = ninos ?: 0,
            plan = plan ?: "BASICO",
            total = total ?: 0,
            fechaViaje = fechaViaje.orEmpty(),
            notas = notas.orEmpty(),
            usuarioId = usuarioId.orEmpty()
        )
    }
}

fun ReservaRemota.toDto(): ReservaRemotaDto = ReservaRemotaDto(
    id = id,
    destinoId = destinoId,
    nombre = nombre,
    correo = correo,
    adultos = adultos,
    ninos = ninos,
    plan = plan,
    total = total,
    fechaViaje = fechaViaje,
    notas = notas,
    usuarioId = usuarioId
)
