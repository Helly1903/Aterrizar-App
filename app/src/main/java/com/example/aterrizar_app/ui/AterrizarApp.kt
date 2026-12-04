package com.example.aterrizar_app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.aterrizar_app.ui.navigation.AterrizarNavHost
import com.example.aterrizar_app.ui.navigation.BarraInferior
import com.example.aterrizar_app.ui.navigation.Rutas
import com.example.aterrizar_app.ui.screens.LoginScreen
import com.example.aterrizar_app.ui.theme.Turquesa
import com.example.aterrizar_app.ui.viewmodel.AterrizarViewModel

@Composable
fun AterrizarApp(
    viewModel: AterrizarViewModel
) {
    val authState by viewModel.authState.collectAsState()
    val usuario = authState.usuario
    LaunchedEffect(viewModel) { viewModel.restaurarSesion() }

    when {
        authState.inicializando -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Turquesa)
        }
        usuario == null -> LoginScreen(
            state = authState,
            onIniciarSesion = { correo, contrasena ->
                viewModel.iniciarSesion(correo, contrasena)
            },
            onRegistrar = { correo, contrasena ->
                viewModel.registrarUsuario(correo, contrasena)
            }
        )
        else -> key(usuario.id) {
            AterrizarContenido(
                viewModel = viewModel,
                onCerrarSesion = { viewModel.cerrarSesion() }
            )
        }
    }
}

@Composable
private fun AterrizarContenido(
    viewModel: AterrizarViewModel,
    onCerrarSesion: () -> Unit
) {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val favoritos by viewModel.favoritos.collectAsState()
    val reservas by viewModel.reservas.collectAsState()
    val reservasRemotas by viewModel.reservasRemotas.collectAsState()
    val clima by viewModel.clima.collectAsState()

    val ocultarBarra = rutaActual == Rutas.RESERVAR ||
            rutaActual == Rutas.EDITAR_RESERVA ||
            rutaActual == Rutas.DETALLE_VIAJE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!ocultarBarra) {
                BarraInferior(
                    rutaActual = rutaActual,
                    cantidadFavoritos = favoritos.size,
                    cantidadReservas = reservas.size,
                    onNavegar = { ruta ->
                        navController.navigate(ruta) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        AterrizarNavHost(
            navController = navController,
            favoritos = favoritos,
            reservas = reservas,
            observarChecklist = { reservaId -> viewModel.observarChecklist(reservaId) },
            onAlternarFavorito = { id -> viewModel.alternarFavorito(id) },
            onCancelarReserva = { id -> viewModel.cancelarReserva(id) },
            onConfirmarReserva = { destino, nombre, correo, adultos, ninos, plan, total, fechaViaje, notas, onResult ->
                viewModel.confirmarReserva(
                    destino = destino,
                    nombre = nombre,
                    correo = correo,
                    adultos = adultos,
                    ninos = ninos,
                    plan = plan,
                    total = total,
                    fechaViaje = fechaViaje,
                    notas = notas,
                    onResult = onResult
                )
            },
            onActualizarReserva = { reservaId, destinoId, nombre, correo, adultos, ninos, plan, total, fechaViaje, notas ->
                viewModel.actualizarReserva(
                    reservaId = reservaId,
                    destinoId = destinoId,
                    nombre = nombre,
                    correo = correo,
                    adultos = adultos,
                    ninos = ninos,
                    plan = plan,
                    total = total,
                    fechaViaje = fechaViaje,
                    notas = notas
                )
            },
            onAgregarChecklistItem = { reservaId, titulo ->
                viewModel.agregarChecklistItem(reservaId, titulo)
            },
            onAlternarChecklistItem = { item ->
                viewModel.alternarChecklistItem(item)
            },
            onEliminarChecklistItem = { item ->
                viewModel.eliminarChecklistItem(item)
            },
            reservasRemotas = reservasRemotas,
            onReintentarReservasRemotas = { viewModel.cargarReservasRemotas() },
            clima = clima,
            onCargarClima = { id -> viewModel.cargarClima(id) },
            onGuardarFotoEquipaje = { reservaId, archivo, onResult ->
                viewModel.guardarFotoEquipaje(reservaId, archivo, onResult)
            },
            onCerrarSesion = onCerrarSesion,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        )
    }
}
