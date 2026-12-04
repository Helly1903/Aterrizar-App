package com.example.aterrizar_app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aterrizar_app.camera.FotoEquipajeStorage
import com.example.aterrizar_app.data.repository.AterrizarRepository
import com.example.aterrizar_app.data.remote.repository.ReservasRemotasRepository
import com.example.aterrizar_app.data.remote.weather.ClimaRepository
import com.example.aterrizar_app.data.session.SessionRepository
import com.example.aterrizar_app.model.ChecklistItem
import com.example.aterrizar_app.model.Destino
import com.example.aterrizar_app.model.Plan
import com.example.aterrizar_app.model.Reserva
import com.example.aterrizar_app.model.ReservaRemota
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.flow.update
import java.io.IOException
import retrofit2.HttpException

class AterrizarViewModel(
    private val repository: AterrizarRepository,
    private val reservasRemotasRepository: ReservasRemotasRepository,
    private val climaRepository: ClimaRepository,
    private val sessionRepository: SessionRepository,
    private val fotoEquipajeStorage: FotoEquipajeStorage
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthUiState())
    val authState = _authState.asStateFlow()

    private val _clima = MutableStateFlow(ClimaUiState())
    val clima = _clima.asStateFlow()

    private val _reservasRemotas = MutableStateFlow(ReservasRemotasUiState())
    val reservasRemotas = _reservasRemotas.asStateFlow()
    private var sincronizacionId = 0
    private var usuarioEnSincronizacion: String? = null

    private val _favoritos = MutableStateFlow<Set<Int>>(emptySet())
    val favoritos = _favoritos.asStateFlow()

    private val _reservas = MutableStateFlow(emptyList<Reserva>())
    val reservas = _reservas.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.sesion.collectLatest { usuario ->
                limpiarDatosVisibles()
                if (usuario != null) {
                    combine(
                        repository.observarFavoritos(usuario.id),
                        repository.observarReservas(usuario.id)
                    ) { favoritosUsuario, reservasUsuario ->
                        favoritosUsuario to reservasUsuario
                    }.collect { (favoritosUsuario, reservasUsuario) ->
                        _favoritos.value = favoritosUsuario
                        _reservas.value = reservasUsuario
                    }
                }
            }
        }
    }

    private fun limpiarDatosVisibles() {
        _favoritos.value = emptySet()
        _reservas.value = emptyList()
    }

    fun restaurarSesion() {
        if (!_authState.value.inicializando) return
        viewModelScope.launch {
            try {
                val usuario = sessionRepository.restaurarSesion()
                _authState.value = AuthUiState(inicializando = false, usuario = usuario)
                usuario?.let { sincronizarReservasRemotas(it.id) }
            } catch (_: Exception) {
                _authState.value = AuthUiState(
                    inicializando = false,
                    error = "No se pudo cargar la sesión. Cierra y vuelve a abrir la app."
                )
            }
        }
    }

    fun iniciarSesion(correo: String, contrasena: String) {
        if (_authState.value.cargando) return
        _authState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val usuario = sessionRepository.iniciarSesion(correo, contrasena)
                limpiarDatosVisibles()
                _authState.value = AuthUiState(inicializando = false, usuario = usuario)
                sincronizarReservasRemotas(usuario.id)
            } catch (error: Exception) {
                _authState.update { it.copy(cargando = false, error = error.message ?: "No se pudo iniciar sesión.") }
            }
        }
    }

    fun registrarUsuario(correo: String, contrasena: String) {
        if (_authState.value.cargando) return
        _authState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val usuario = sessionRepository.registrar(correo, contrasena)
                limpiarDatosVisibles()
                _authState.value = AuthUiState(inicializando = false, usuario = usuario)
                sincronizarReservasRemotas(usuario.id)
            } catch (error: Exception) {
                _authState.update {
                    it.copy(cargando = false, error = error.message ?: "No se pudo crear la cuenta.")
                }
            }
        }
    }

    fun cerrarSesion() {
        sincronizacionId++
        usuarioEnSincronizacion = null
        sessionRepository.cerrarSesion()
        limpiarDatosVisibles()
        _authState.value = AuthUiState(inicializando = false)
        _reservasRemotas.value = ReservasRemotasUiState()
        _clima.value = ClimaUiState()
    }

    fun cargarReservasRemotas() {
        val usuarioId = sessionRepository.sesion.value?.id ?: return
        sincronizarReservasRemotas(usuarioId)
    }

    private fun sincronizarReservasRemotas(usuarioId: String) {
        if (_reservasRemotas.value.cargando && usuarioEnSincronizacion == usuarioId) return
        if (_reservasRemotas.value.guardando) return
        usuarioEnSincronizacion = usuarioId
        val idSincronizacion = ++sincronizacionId
        _reservasRemotas.value = ReservasRemotasUiState(cargando = true)
        viewModelScope.launch {
            try {
                val todasEnLaNube = reservasRemotasRepository.obtenerReservas()
                val propiasEnLaNube = todasEnLaNube.filter { it.usuarioId == usuarioId }
                propiasEnLaNube.forEach { repository.guardarReservaRemota(it, usuarioId) }

                val sincronizadas = propiasEnLaNube.toMutableList()
                repository.reservasDeUsuario(usuarioId).forEach { reserva ->
                    val remotaExistente = reserva.remoteId?.let { id ->
                        todasEnLaNube.firstOrNull { it.id == id }
                    }
                    val datos = ReservaRemota(
                        id = remotaExistente?.id.orEmpty(),
                        destinoId = reserva.destino.id,
                        nombre = reserva.nombre,
                        correo = reserva.correo,
                        adultos = reserva.adultos,
                        ninos = reserva.ninos,
                        plan = reserva.plan.name,
                        total = reserva.total,
                        fechaViaje = reserva.fechaViaje,
                        notas = reserva.notas,
                        usuarioId = usuarioId
                    )
                    when {
                        remotaExistente == null || remotaExistente.usuarioId.isNotBlank() &&
                                remotaExistente.usuarioId != usuarioId -> {
                            val creada = reservasRemotasRepository.crearReserva(datos)
                            repository.vincularReservaRemota(reserva.id, usuarioId, creada.id)
                            sincronizadas.add(creada)
                        }
                        remotaExistente != null && remotaExistente.usuarioId.isBlank() -> {
                            val actualizada = datos.copy(id = remotaExistente.id)
                            reservasRemotasRepository.actualizarReserva(actualizada)
                            sincronizadas.add(actualizada)
                        }
                    }
                }
                if (sincronizacionId == idSincronizacion && sessionRepository.sesion.value?.id == usuarioId) {
                    _reservasRemotas.value = ReservasRemotasUiState(
                        reservas = sincronizadas.distinctBy { reserva -> reserva.id }
                    )
                }
            } catch (error: Exception) {
                if (sincronizacionId == idSincronizacion && sessionRepository.sesion.value?.id == usuarioId) {
                    _reservasRemotas.value = ReservasRemotasUiState(error = mensajeError(error))
                }
            }
        }
    }

    fun cargarClima(destinoId: Int) {
        if (_clima.value.destinoId == destinoId && _clima.value.cargando) return
        _clima.value = ClimaUiState(destinoId = destinoId, cargando = true)
        viewModelScope.launch {
            try {
                val datos = climaRepository.obtenerClima(destinoId)
                if (_clima.value.destinoId == destinoId) {
                    _clima.value = ClimaUiState(destinoId = destinoId, clima = datos)
                }
            } catch (error: Exception) {
                if (_clima.value.destinoId == destinoId) {
                    _clima.value = ClimaUiState(
                        destinoId = destinoId,
                        error = when (error) {
                            is IOException -> "No se pudo conectar para consultar el clima. Revisa tu conexión."
                            is HttpException -> "El servicio del clima respondió con error (${error.code()})."
                            else -> "No se pudo consultar el clima en este momento."
                        }
                    )
                }
            }
        }
    }

    private fun mensajeError(error: Exception): String = when (error) {
        is IOException -> "No se pudo conectar. Revisa Internet e inténtalo de nuevo."
        is HttpException -> "MockAPI respondió con error (${error.code()}). Inténtalo de nuevo."
        else -> "No se pudo completar la operación. Inténtalo de nuevo."
    }

    fun alternarFavorito(destinoId: Int) {
        val usuarioId = sessionRepository.sesion.value?.id ?: return
        viewModelScope.launch {
            repository.alternarFavorito(usuarioId, destinoId)
        }
    }

    fun confirmarReserva(
        destino: Destino,
        nombre: String,
        correo: String,
        adultos: Int,
        ninos: Int,
        plan: Plan,
        total: Int,
        fechaViaje: String = "",
        notas: String = "",
        onResult: (String?) -> Unit = {}
    ) {
        val usuarioId = sessionRepository.sesion.value?.id ?: run {
            onResult("Inicia sesión para crear una reserva.")
            return
        }
        if (_reservasRemotas.value.guardando) return
        _reservasRemotas.update { it.copy(guardando = true, error = null, mensajeExito = null) }
        viewModelScope.launch {
            var creadaEnLaNube: ReservaRemota? = null
            try {
                val remota = reservasRemotasRepository.crearReserva(
                    ReservaRemota(
                        id = "",
                        destinoId = destino.id,
                        nombre = nombre,
                        correo = correo,
                        adultos = adultos,
                        ninos = ninos,
                        plan = plan.name,
                        total = total,
                        fechaViaje = fechaViaje,
                        notas = notas,
                        usuarioId = usuarioId
                    )
                )
                creadaEnLaNube = remota
                repository.confirmarReserva(
                    destino = destino,
                    nombre = nombre,
                    correo = correo,
                    adultos = adultos,
                    ninos = ninos,
                    plan = plan,
                    total = total,
                    fechaViaje = fechaViaje,
                    notas = notas,
                    remoteId = remota.id,
                    usuarioId = usuarioId
                )
                if (sessionRepository.sesion.value?.id == usuarioId) {
                    _reservasRemotas.update {
                        it.copy(
                            reservas = listOf(remota) + it.reservas.filterNot { actual -> actual.id == remota.id },
                            guardando = false,
                            error = null,
                            mensajeExito = "Reserva guardada en el dispositivo y en la nube"
                        )
                    }
                }
                onResult(null)
            } catch (error: Exception) {
                creadaEnLaNube?.let { remota ->
                    runCatching { reservasRemotasRepository.eliminarReserva(remota.id) }
                }
                if (sessionRepository.sesion.value?.id == usuarioId) {
                    _reservasRemotas.update {
                        it.copy(guardando = false, error = mensajeError(error))
                    }
                }
                onResult(mensajeError(error))
            }
        }
    }

    fun actualizarReserva(
        reservaId: Int,
        destinoId: Int,
        nombre: String,
        correo: String,
        adultos: Int,
        ninos: Int,
        plan: Plan,
        total: Int,
        fechaViaje: String,
        notas: String
    ) {
        viewModelScope.launch {
            val usuarioId = sessionRepository.sesion.value?.id ?: return@launch
            val existente = repository.reservasDeUsuario(usuarioId).firstOrNull { it.id == reservaId }
            try {
                existente?.remoteId?.let { remoteId ->
                    reservasRemotasRepository.actualizarReserva(
                        ReservaRemota(remoteId, destinoId, nombre, correo, adultos, ninos,
                            plan.name, total, fechaViaje, notas, usuarioId)
                    )
                }
                repository.actualizarReserva(
                    reservaId, destinoId, nombre, correo, adultos, ninos, plan, total, fechaViaje,
                    notas, existente?.remoteId, usuarioId
                )
                if (sessionRepository.sesion.value?.id == usuarioId) cargarReservasRemotas()
            } catch (error: Exception) {
                if (sessionRepository.sesion.value?.id == usuarioId) {
                    _reservasRemotas.update { it.copy(error = mensajeError(error)) }
                }
            }
        }
    }

    fun cancelarReserva(reservaId: Int) {
        viewModelScope.launch {
            val usuarioId = sessionRepository.sesion.value?.id ?: return@launch
            val existente = repository.reservasDeUsuario(usuarioId).firstOrNull { it.id == reservaId }
            try {
                existente?.remoteId?.let { reservasRemotasRepository.eliminarReserva(it) }
                val fotoEliminada = repository.cancelarReserva(reservaId, usuarioId)
                fotoEquipajeStorage.eliminarFoto(fotoEliminada)
                if (sessionRepository.sesion.value?.id == usuarioId) cargarReservasRemotas()
            } catch (error: Exception) {
                if (sessionRepository.sesion.value?.id == usuarioId) {
                    _reservasRemotas.update { it.copy(error = mensajeError(error)) }
                }
            }
        }
    }

    fun guardarFotoEquipaje(
        reservaId: Int,
        archivoTemporal: File,
        onResult: (String?) -> Unit
    ) {
        val usuarioId = sessionRepository.sesion.value?.id
        if (usuarioId == null) {
            viewModelScope.launch { fotoEquipajeStorage.eliminarTemporal(archivoTemporal) }
            onResult("Inicia sesión para guardar la foto de tu equipaje.")
            return
        }

        viewModelScope.launch {
            var nuevaRuta: String? = null
            try {
                val rutaNueva = fotoEquipajeStorage.guardarFotoTemporal(archivoTemporal, reservaId)
                nuevaRuta = rutaNueva
                val rutaAnterior = repository.actualizarFotoEquipaje(
                    reservaId = reservaId,
                    usuarioId = usuarioId,
                    fotoPath = rutaNueva
                )
                fotoEquipajeStorage.eliminarFoto(rutaAnterior)
                onResult(null)
            } catch (error: Exception) {
                if (nuevaRuta != null) {
                    fotoEquipajeStorage.eliminarFoto(nuevaRuta)
                } else {
                    fotoEquipajeStorage.eliminarTemporal(archivoTemporal)
                }
                onResult(error.message ?: "No se pudo guardar la foto. Inténtalo de nuevo.")
            }
        }
    }

    fun observarChecklist(reservaId: Int): Flow<List<ChecklistItem>> =
        repository.observarChecklist(reservaId)

    fun agregarChecklistItem(reservaId: Int, titulo: String) {
        if (titulo.isBlank()) return
        viewModelScope.launch {
            repository.agregarChecklistItem(reservaId, titulo)
        }
    }

    fun alternarChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            repository.alternarChecklistItem(item)
        }
    }

    fun eliminarChecklistItem(item: ChecklistItem) {
        viewModelScope.launch {
            repository.eliminarChecklistItem(item)
        }
    }
}

class AterrizarViewModelFactory(
    private val repository: AterrizarRepository,
    private val reservasRemotasRepository: ReservasRemotasRepository,
    private val climaRepository: ClimaRepository,
    private val sessionRepository: SessionRepository,
    private val fotoEquipajeStorage: FotoEquipajeStorage
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AterrizarViewModel::class.java))
        return AterrizarViewModel(
            repository,
            reservasRemotasRepository,
            climaRepository,
            sessionRepository,
            fotoEquipajeStorage
        ) as T
    }
}
