package com.example.aterrizar_app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE correoNormalizado = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contarUsuarios(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(usuario: UsuarioEntity)

    @Query("UPDATE reservas SET usuarioId = :usuarioId WHERE usuarioId = ''")
    suspend fun asignarReservasLocalesSinUsuario(usuarioId: String)

    @Query("UPDATE favoritos SET usuarioId = :usuarioId WHERE usuarioId = ''")
    suspend fun asignarFavoritosLocalesSinUsuario(usuarioId: String)

    @Transaction
    suspend fun registrar(usuario: UsuarioEntity): Boolean {
        val esPrimerUsuario = contarUsuarios() == 0
        insertar(usuario)
        if (esPrimerUsuario) {
            asignarReservasLocalesSinUsuario(usuario.id)
            asignarFavoritosLocalesSinUsuario(usuario.id)
        }
        return esPrimerUsuario
    }
}
