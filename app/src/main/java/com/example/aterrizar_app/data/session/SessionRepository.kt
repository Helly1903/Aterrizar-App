package com.example.aterrizar_app.data.session

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.util.Base64
import com.example.aterrizar_app.data.local.UsuarioDao
import com.example.aterrizar_app.data.local.UsuarioEntity
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionRepository(
    context: Context,
    private val usuarioDao: UsuarioDao
) {
    private val preferences = context.getSharedPreferences("aterrizar_session", Context.MODE_PRIVATE)
    private val _sesion = MutableStateFlow<UsuarioSesion?>(null)
    val sesion = _sesion.asStateFlow()

    suspend fun restaurarSesion(): UsuarioSesion? {
        val userId = preferences.getString(KEY_USUARIO_ID, null)
        val usuario = userId?.let { usuarioDao.buscarPorId(it) }
        return usuario?.toSession().also { _sesion.value = it }
    }

    suspend fun iniciarSesion(correo: String, contrasena: String): UsuarioSesion {
        val correoKey = normalizarCorreo(correo)
        val usuario = usuarioDao.buscarPorCorreo(correoKey)
            ?: throw SessionException("El correo o la contraseña no son correctos.")
        val sal = Base64.decode(usuario.sal, Base64.NO_WRAP)
        val hashAlmacenado = Base64.decode(usuario.contrasenaHash, Base64.NO_WRAP)
        val hashIngresado = withContext(Dispatchers.Default) {
            PasswordHasher.calcular(contrasena, sal)
        }
        if (!MessageDigest.isEqual(hashAlmacenado, hashIngresado)) {
            throw SessionException("El correo o la contraseña no son correctos.")
        }
        return usuario.toSession().also(::guardarSesion)
    }

    suspend fun registrar(correo: String, contrasena: String): UsuarioSesion {
        val correoLimpio = correo.trim()
        val correoKey = normalizarCorreo(correoLimpio)
        if (!EMAIL_REGEX.matches(correoLimpio)) {
            throw SessionException("Escribe un correo válido.")
        }
        if (contrasena.length < 6) {
            throw SessionException("La contraseña debe tener al menos 6 caracteres.")
        }
        if (usuarioDao.buscarPorCorreo(correoKey) != null) {
            throw SessionException("Ya existe una cuenta con ese correo.")
        }

        val sal = PasswordHasher.nuevaSal()
        val hash = withContext(Dispatchers.Default) {
            PasswordHasher.calcular(contrasena, sal)
        }
        val usuario = UsuarioEntity(
            id = UUID.randomUUID().toString(),
            correo = correoLimpio,
            correoNormalizado = correoKey,
            contrasenaHash = PasswordHasher.codificar(hash),
            sal = PasswordHasher.codificar(sal)
        )
        try {
            usuarioDao.registrar(usuario)
        } catch (_: SQLiteConstraintException) {
            throw SessionException("Ya existe una cuenta con ese correo.")
        }
        return usuario.toSession().also(::guardarSesion)
    }

    fun cerrarSesion() {
        preferences.edit().remove(KEY_USUARIO_ID).apply()
        _sesion.value = null
    }

    private fun guardarSesion(usuario: UsuarioSesion) {
        preferences.edit().putString(KEY_USUARIO_ID, usuario.id).apply()
        _sesion.value = usuario
    }

    private fun UsuarioEntity.toSession() = UsuarioSesion(id = id, correo = correo)

    private fun normalizarCorreo(correo: String) = correo.trim().lowercase(Locale.ROOT)

    companion object {
        private const val KEY_USUARIO_ID = "usuario_id"
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}

class SessionException(message: String) : Exception(message)

private object PasswordHasher {
    private const val ITERACIONES = 120_000
    private const val TAMANO_BITS = 256

    fun nuevaSal(): ByteArray = ByteArray(16).also(SecureRandom()::nextBytes)

    fun calcular(contrasena: String, sal: ByteArray): ByteArray {
        val spec = PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, TAMANO_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(spec)
            .encoded
            .also { spec.clearPassword() }
    }

    fun codificar(valor: ByteArray): String = Base64.encodeToString(valor, Base64.NO_WRAP)
}
