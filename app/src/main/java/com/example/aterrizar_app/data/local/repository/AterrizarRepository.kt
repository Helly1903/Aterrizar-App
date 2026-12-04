package com.example.aterrizar_app.data.repository

import com.example.aterrizar_app.data.destinos
import com.example.aterrizar_app.data.local.AterrizarDao
import com.example.aterrizar_app.data.local.ChecklistItemEntity
import com.example.aterrizar_app.data.local.FavoritoEntity
import com.example.aterrizar_app.data.local.ReservaEntity
import com.example.aterrizar_app.model.ChecklistItem
import com.example.aterrizar_app.model.Destino
import com.example.aterrizar_app.model.Plan
import com.example.aterrizar_app.model.Reserva
import com.example.aterrizar_app.model.ReservaRemota
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AterrizarRepository(
    private val dao: AterrizarDao
) {

    fun observarFavoritos(usuarioId: String): Flow<Set<Int>> = dao.observeFavoritos(usuarioId).map { entities ->
        entities.map { it.destinoId }.toSet()
    }

    fun observarReservas(usuarioId: String): Flow<List<Reserva>> = dao.observeReservas(usuarioId).map { entities ->
        entities.mapNotNull { entity -> entity.toModel() }
    }

    suspend fun alternarFavorito(usuarioId: String, destinoId: Int) {
        val existente = dao.findFavoritoById(usuarioId, destinoId)
        if (existente != null) {
            dao.deleteFavorito(existente)
        } else {
            dao.insertFavorito(FavoritoEntity(usuarioId = usuarioId, destinoId = destinoId))
        }
    }

    suspend fun confirmarReserva(
        destino: Destino,
        nombre: String,
        correo: String,
        adultos: Int,
        ninos: Int,
        plan: Plan,
        total: Int,
        fechaViaje: String = "",
        notas: String = "",
        remoteId: String? = null,
        usuarioId: String
    ) {
        val entity = ReservaEntity(
            destinoId = destino.id,
            nombre = nombre,
            correo = correo,
            adultos = adultos,
            ninos = ninos,
            plan = plan.name,
            total = total,
            fechaViaje = fechaViaje,
            notas = notas,
            remoteId = remoteId,
            usuarioId = usuarioId
        )
        dao.insertReserva(entity)
    }

    suspend fun actualizarReserva(
        reservaId: Int,
        destinoId: Int,
        nombre: String,
        correo: String,
        adultos: Int,
        ninos: Int,
        plan: Plan,
        total: Int,
        fechaViaje: String,
        notas: String,
        remoteId: String? = null,
        usuarioId: String
    ) {
        val reservaExistente = dao.findReservaById(reservaId, usuarioId)
        val entity = ReservaEntity(
            id = reservaId,
            destinoId = destinoId,
            nombre = nombre,
            correo = correo,
            adultos = adultos,
            ninos = ninos,
            plan = plan.name,
            total = total,
            fechaViaje = fechaViaje,
            notas = notas,
            remoteId = remoteId,
            usuarioId = usuarioId,
            fotoEquipajePath = reservaExistente?.fotoEquipajePath
        )
        dao.updateReserva(entity)
    }

    suspend fun cancelarReserva(reservaId: Int, usuarioId: String): String? {
        val existente = dao.findReservaById(reservaId, usuarioId) ?: return null
        dao.deleteReserva(existente)
        return existente.fotoEquipajePath
    }

    suspend fun actualizarFotoEquipaje(
        reservaId: Int,
        usuarioId: String,
        fotoPath: String
    ): String? {
        val existente = dao.findReservaById(reservaId, usuarioId)
            ?: throw IllegalStateException("No se encontró la reserva para guardar la foto.")
        dao.updateReserva(existente.copy(fotoEquipajePath = fotoPath))
        return existente.fotoEquipajePath
    }

    suspend fun vincularReservaRemota(reservaId: Int, usuarioId: String, remoteId: String) {
        val existente = dao.findReservaById(reservaId, usuarioId) ?: return
        dao.updateReserva(existente.copy(remoteId = remoteId))
    }

    suspend fun guardarReservaRemota(reserva: ReservaRemota, usuarioId: String) {
        val existente = dao.findReservaByRemoteId(reserva.id)
        if (existente != null && existente.usuarioId.isNotEmpty() && existente.usuarioId != usuarioId) return
        val entidad = ReservaEntity(
                id = existente?.id ?: 0,
                destinoId = reserva.destinoId,
                nombre = reserva.nombre,
                correo = reserva.correo,
                adultos = reserva.adultos,
                ninos = reserva.ninos,
                plan = reserva.plan,
                total = reserva.total,
                fechaViaje = reserva.fechaViaje,
                notas = reserva.notas,
                remoteId = reserva.id,
                usuarioId = usuarioId,
                fotoEquipajePath = existente?.fotoEquipajePath
            )
        if (existente == null) dao.insertReserva(entidad) else dao.updateReserva(entidad)
    }

    suspend fun reservasDeUsuario(usuarioId: String): List<Reserva> =
        dao.observeReservas(usuarioId).first().mapNotNull { it.toModel() }

    fun observarChecklist(reservaId: Int): Flow<List<ChecklistItem>> =
        dao.observeChecklistPorReserva(reservaId).map { lista ->
            lista.map { it.toModel() }
        }

    suspend fun agregarChecklistItem(reservaId: Int, titulo: String) {
        dao.insertChecklistItem(
            ChecklistItemEntity(
                reservaId = reservaId,
                titulo = titulo.trim(),
                completado = false
            )
        )
    }

    suspend fun alternarChecklistItem(item: ChecklistItem) {
        dao.updateChecklistItem(
            ChecklistItemEntity(
                id = item.id,
                reservaId = item.reservaId,
                titulo = item.titulo,
                completado = !item.completado
            )
        )
    }

    suspend fun eliminarChecklistItem(item: ChecklistItem) {
        dao.deleteChecklistItem(
            ChecklistItemEntity(
                id = item.id,
                reservaId = item.reservaId,
                titulo = item.titulo,
                completado = item.completado
            )
        )
    }
}

private fun ReservaEntity.toModel(): Reserva? {
    val destinoEncontrado = destinos.find { it.id == destinoId } ?: return null
    val planEncontrado = Plan.entries.firstOrNull { it.name == plan } ?: Plan.BASICO
    return Reserva(
        id = id,
        destino = destinoEncontrado,
        nombre = nombre,
        correo = correo,
        adultos = adultos,
        ninos = ninos,
        plan = planEncontrado,
        total = total,
        fechaViaje = fechaViaje,
        notas = notas,
        remoteId = remoteId,
        fotoEquipajePath = fotoEquipajePath
    )
}

private fun ChecklistItemEntity.toModel(): ChecklistItem = ChecklistItem(
    id = id,
    reservaId = reservaId,
    titulo = titulo,
    completado = completado
)
