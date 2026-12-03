package com.example.aterrizar_app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aterrizar_app.data.repository.AterrizarRepository
import com.example.aterrizar_app.data.remote.repository.ReservasRemotasRepository
import com.example.aterrizar_app.data.remote.weather.ClimaRepository
import com.example.aterrizar_app.model.ChecklistItem
import com.example.aterrizar_app.model.Destino
import com.example.aterrizar_app.model.Plan
import com.example.aterrizar_app.model.ReservaRemota
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import java.io.IOException
import retrofit2.HttpException

class AterrizarViewModel(
    private val repository: AterrizarRepository,
    private val reservasRemotasRepository: ReservasRemotasRepository,
    private val climaRepository: ClimaRepository
) : ViewModel() {

    private val _clima = MutableStateFlow(ClimaUiState())
    val clima = _clima.asStateFlow()

    private val _reservasRemotas = MutableStateFlow(ReservasRemotasUiState())
    val reservasRemotas = _reservasRemotas.asStateFlow()

    init {
        cargarReservasRemotas()
    }

    val favoritos = repository.favoritos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptySet()
    )

    val reservas = repository.reservas.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun cargarReservasRemotas() {
        if (_reservasRemotas.value.cargando || _reservasRemotas.value.guardando) return
        _reservasRemotas.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val lista = reservasRemotasRepository.obtenerReservas()
                lista.forEach { repository.guardarReservaRemota(it) }
                repository.reservas.first()
                    .filter { it.remoteId == null }
                    .forEach { reserva ->
                        val remota = reservasRemotasRepository.crearReserva(
                            ReservaRemota(
                                id = "",
                                destinoId = reserva.destino.id,
                                nombre = reserva.nombre,
                                correo = reserva.correo,
                                adultos = reserva.adultos,
                                ninos = reserva.ninos,
                                plan = reserva.plan.name,
                                total = reserva.total,
                                fechaViaje = reserva.fechaViaje,
                                notas = reserva.notas
                            )
                        )
                        repository.vincularReservaRemota(reserva.id, remota.id)
                    }
                _reservasRemotas.update {
                    it.copy(reservas = lista, cargando = false, error = null)
                }
            } catch (error: Exception) {
                _reservasRemotas.update {
                    it.copy(cargando = false, error = mensajeError(error))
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

    fun crearReservaRemota(reserva: ReservaRemota) {
        ejecutarCambioRemoto("Reserva creada en MockAPI") {
            reservasRemotasRepository.crearReserva(reserva)
        }
    }

    fun actualizarReservaRemota(reserva: ReservaRemota) {
        ejecutarCambioRemoto("Reserva actualizada en MockAPI") {
            reservasRemotasRepository.actualizarReserva(reserva)
        }
    }

    fun eliminarReservaRemota(id: String) {
        ejecutarCambioRemoto("Reserva eliminada de MockAPI") {
            reservasRemotasRepository.eliminarReserva(id)
        }
    }

    private fun ejecutarCambioRemoto(mensaje: String, cambio: suspend () -> Unit) {
        if (_reservasRemotas.value.guardando || _reservasRemotas.value.cargando) return
        _reservasRemotas.update {
            it.copy(guardando = true, error = null, mensajeExito = null)
        }
        viewModelScope.launch {
            var cambioRealizado = false
            try {
                cambio()
                cambioRealizado = true
                val lista = reservasRemotasRepository.obtenerReservas()
                _reservasRemotas.update {
                    it.copy(
                        reservas = lista,
                        guardando = false,
                        error = null,
                        mensajeExito = mensaje
                    )
                }
            } catch (error: Exception) {
                _reservasRemotas.update {
                    it.copy(
                        guardando = false,
                        error = if (cambioRealizado) {
                            "Se guardó el cambio, pero no se pudo actualizar la lista. Reintenta."
                        } else {
                            mensajeError(error)
                        },
                        mensajeExito = if (cambioRealizado) mensaje else null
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
        viewModelScope.launch {
            repository.alternarFavorito(destinoId)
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
                        notas = notas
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
                    remoteId = remota.id
                )
                _reservasRemotas.update {
                    it.copy(
                        reservas = listOf(remota) + it.reservas.filterNot { actual -> actual.id == remota.id },
                        guardando = false,
                        error = null,
                        mensajeExito = "Reserva guardada en el dispositivo y en la nube"
                    )
                }
                onResult(null)
            } catch (error: Exception) {
                creadaEnLaNube?.let { remota ->
                    runCatching { reservasRemotasRepository.eliminarReserva(remota.id) }
                }
                _reservasRemotas.update {
                    it.copy(guardando = false, error = mensajeError(error))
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
            val existente = repository.reservas.first().firstOrNull { it.id == reservaId }
            try {
                existente?.remoteId?.let { remoteId ->
                    reservasRemotasRepository.actualizarReserva(
                        ReservaRemota(remoteId, destinoId, nombre, correo, adultos, ninos,
                            plan.name, total, fechaViaje, notas)
                    )
                }
                repository.actualizarReserva(
                    reservaId, destinoId, nombre, correo, adultos, ninos, plan, total, fechaViaje,
                    notas, existente?.remoteId
                )
                cargarReservasRemotas()
            } catch (error: Exception) {
                _reservasRemotas.update { it.copy(error = mensajeError(error)) }
            }
        }
    }

    fun cancelarReserva(reservaId: Int) {
        viewModelScope.launch {
            val existente = repository.reservas.first().firstOrNull { it.id == reservaId }
            try {
                existente?.remoteId?.let { reservasRemotasRepository.eliminarReserva(it) }
                repository.cancelarReserva(reservaId)
                cargarReservasRemotas()
            } catch (error: Exception) {
                _reservasRemotas.update { it.copy(error = mensajeError(error)) }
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
    private val climaRepository: ClimaRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AterrizarViewModel::class.java))
        return AterrizarViewModel(repository, reservasRemotasRepository, climaRepository) as T
    }
}
