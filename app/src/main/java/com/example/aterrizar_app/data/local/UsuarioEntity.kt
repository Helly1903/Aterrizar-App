package com.example.aterrizar_app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correoNormalizado"], unique = true)]
)
data class UsuarioEntity(
    @PrimaryKey val id: String,
    val correo: String,
    val correoNormalizado: String,
    val contrasenaHash: String,
    val sal: String
)
