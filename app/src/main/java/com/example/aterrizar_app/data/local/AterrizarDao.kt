package com.example.aterrizar_app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AterrizarDao {

    // --- Favoritos ---
    @Query("SELECT * FROM favoritos WHERE usuarioId = :usuarioId")
    fun observeFavoritos(usuarioId: String): Flow<List<FavoritoEntity>>

    @Query("SELECT * FROM favoritos WHERE usuarioId = :usuarioId AND destinoId = :destinoId LIMIT 1")
    suspend fun findFavoritoById(usuarioId: String, destinoId: Int): FavoritoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorito(favorito: FavoritoEntity)

    @Delete
    suspend fun deleteFavorito(favorito: FavoritoEntity)

    // --- Reservas (CRUD completo) ---
    @Query("SELECT * FROM reservas WHERE usuarioId = :usuarioId ORDER BY id DESC")
    fun observeReservas(usuarioId: String): Flow<List<ReservaEntity>>

    @Query("SELECT * FROM reservas WHERE id = :id AND usuarioId = :usuarioId LIMIT 1")
    suspend fun findReservaById(id: Int, usuarioId: String): ReservaEntity?

    @Query("SELECT * FROM reservas WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findReservaByRemoteId(remoteId: String): ReservaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReserva(reserva: ReservaEntity)

    @Update
    suspend fun updateReserva(reserva: ReservaEntity)

    @Delete
    suspend fun deleteReserva(reserva: ReservaEntity)

    // --- Checklist por Reserva (Entidad relacionada) ---
    @Query("SELECT * FROM checklist_items WHERE reservaId = :reservaId ORDER BY id ASC")
    fun observeChecklistPorReserva(reservaId: Int): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: ChecklistItemEntity)

    @Update
    suspend fun updateChecklistItem(item: ChecklistItemEntity)

    @Delete
    suspend fun deleteChecklistItem(item: ChecklistItemEntity)
}
