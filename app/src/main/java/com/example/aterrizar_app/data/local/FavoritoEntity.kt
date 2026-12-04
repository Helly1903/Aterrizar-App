package com.example.aterrizar_app.data.local

import androidx.room.Entity

@Entity(tableName = "favoritos", primaryKeys = ["usuarioId", "destinoId"])
data class FavoritoEntity(
    @androidx.room.ColumnInfo(defaultValue = "''") val usuarioId: String,
    val destinoId: Int
)
