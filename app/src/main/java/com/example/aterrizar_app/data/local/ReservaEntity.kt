package com.example.aterrizar_app.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "reservas")
data class ReservaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val destinoId: Int,
    val nombre: String,
    val correo: String,
    val adultos: Int,
    val ninos: Int,
    val plan: String,
    val total: Int,
    val fechaViaje: String = "",
    val notas: String = "",
    @ColumnInfo(defaultValue = "NULL")
    val remoteId: String? = null,
    @ColumnInfo(defaultValue = "''")
    val usuarioId: String = "",
    @ColumnInfo(defaultValue = "NULL")
    val fotoEquipajePath: String? = null
)
