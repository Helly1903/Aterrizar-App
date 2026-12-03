package com.example.aterrizar_app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.aterrizar_app.data.destinos
import com.example.aterrizar_app.model.Plan
import com.example.aterrizar_app.model.ReservaRemota
import com.example.aterrizar_app.ui.theme.AzulOceano
import com.example.aterrizar_app.ui.theme.NaranjaAtardecer
import com.example.aterrizar_app.ui.theme.RojoCancelar
import com.example.aterrizar_app.ui.theme.Turquesa
import com.example.aterrizar_app.ui.theme.VerdeMontana
import com.example.aterrizar_app.ui.viewmodel.ReservasRemotasUiState
import com.example.aterrizar_app.util.calcularCotizacion
import com.example.aterrizar_app.util.formatoPrecio
import com.example.aterrizar_app.util.textoViajeros

private val correoRemotoRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

@Composable
fun ReservasRemotasSection(
    state: ReservasRemotasUiState,
    onReintentar: () -> Unit,
    onCrear: (ReservaRemota) -> Unit,
    onActualizar: (ReservaRemota) -> Unit,
    onEliminar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var reservaEditada by remember { mutableStateOf<ReservaRemota?>(null) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    var reservaPorEliminar by remember { mutableStateOf<ReservaRemota?>(null) }
    var envioIniciado by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Reservas en la nube",
            color = AzulOceano,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Reservas guardadas en MockAPI",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Button(
            onClick = {
                reservaEditada = null
                mostrarFormulario = true
            },
            enabled = !state.guardando && !state.cargando,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NaranjaAtardecer)
        ) {
            Text("＋ Nueva reserva", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        if (state.cargando) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Turquesa)
            }
        }

        state.error?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onReintentar, enabled = !state.cargando) {
                Text("Reintentar", color = AzulOceano)
            }
        }

        state.mensajeExito?.let { mensaje ->
            Text(text = mensaje, color = Turquesa, style = MaterialTheme.typography.bodyMedium)
        }

        if (!state.cargando && state.error == null && state.reservas.isEmpty()) {
            EstadoVacio(
                emoji = "☁️",
                titulo = "Aún no hay reservas en la nube",
                mensaje = "Crea una reserva y aparecerá aquí."
            )
        }

        state.reservas.forEach { reserva ->
            ReservaRemotaCard(
                reserva = reserva,
                bloqueada = state.guardando || state.cargando,
                onEditar = {
                    reservaEditada = reserva
                    mostrarFormulario = true
                },
                onEliminar = { reservaPorEliminar = reserva }
            )
        }
    }

    if (mostrarFormulario) {
        ReservaRemotaFormScreen(
            reserva = reservaEditada,
            guardando = state.guardando || state.cargando,
            onVolver = { if (!state.guardando && !state.cargando) mostrarFormulario = false },
            onGuardar = { reserva ->
                if (reservaEditada == null) onCrear(reserva) else onActualizar(reserva)
            }
        )
        LaunchedEffect(state.guardando, state.mensajeExito) {
            if (state.guardando) {
                envioIniciado = true
            } else if (envioIniciado && state.mensajeExito != null) {
                mostrarFormulario = false
                envioIniciado = false
            }
        }
    }

    reservaPorEliminar?.let { reserva ->
        AlertDialog(
            onDismissRequest = { if (!state.guardando) reservaPorEliminar = null },
            title = { Text("¿Eliminar reserva remota?") },
            text = { Text("Se eliminará de MockAPI la reserva de ${reserva.nombre}.") },
            confirmButton = {
                TextButton(
                    enabled = !state.guardando,
                    onClick = {
                        onEliminar(reserva.id)
                        reservaPorEliminar = null
                    }
                ) { Text("Eliminar", color = RojoCancelar) }
            },
            dismissButton = {
                TextButton(onClick = { reservaPorEliminar = null }) { Text("Conservar") }
            }
        )
    }
}

@Composable
private fun ReservaRemotaCard(
    reserva: ReservaRemota,
    bloqueada: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val destino = destinos.find { it.id == reserva.destinoId }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (destino != null) {
                    Image(
                        painter = painterResource(id = destino.imagen),
                        contentDescription = destino.nombre,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = destino?.nombre ?: "Destino ${reserva.destinoId}",
                        color = AzulOceano,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = destino?.pais.orEmpty(),
                        color = Turquesa,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = destino?.let { "📅 ${it.duracion}" } ?: "Reserva de viaje",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            if (reserva.fechaViaje.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "🗓️ Fecha de salida: ${reserva.fechaViaje}",
                    color = AzulOceano,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("👤 Titular: ${reserva.nombre}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = reserva.correo,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "👥 ${textoViajeros(reserva.adultos, reserva.ninos)} · Plan ${etiquetaPlan(reserva.plan)}",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
            if (reserva.notas.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "📝 ${reserva.notas}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatoPrecio(reserva.total),
                color = NaranjaAtardecer,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEditar,
                    enabled = !bloqueada,
                    border = BorderStroke(1.dp, AzulOceano),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulOceano),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Editar") }
                OutlinedButton(
                    onClick = onEliminar,
                    enabled = !bloqueada,
                    border = BorderStroke(1.dp, RojoCancelar),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoCancelar),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Eliminar") }
            }
        }
    }
}

@Composable
private fun ReservaRemotaFormScreen(
    reserva: ReservaRemota?,
    guardando: Boolean,
    onVolver: () -> Unit,
    onGuardar: (ReservaRemota) -> Unit
) {
    val destinoInicial = remember(reserva?.id) {
        destinos.find { it.id == reserva?.destinoId } ?: destinos.first()
    }
    var destinoId by remember(reserva?.id) { mutableStateOf(destinoInicial.id) }
    var nombre by remember(reserva?.id) { mutableStateOf(reserva?.nombre.orEmpty()) }
    var correo by remember(reserva?.id) { mutableStateOf(reserva?.correo.orEmpty()) }
    var adultos by remember(reserva?.id) { mutableStateOf(reserva?.adultos ?: 1) }
    var ninos by remember(reserva?.id) { mutableStateOf(reserva?.ninos ?: 0) }
    var plan by remember(reserva?.id) {
        mutableStateOf(Plan.entries.firstOrNull { it.name == reserva?.plan } ?: Plan.BASICO)
    }
    var fechaViaje by remember(reserva?.id) { mutableStateOf(reserva?.fechaViaje.orEmpty()) }
    var notas by remember(reserva?.id) { mutableStateOf(reserva?.notas.orEmpty()) }
    var menuDestinoAbierto by remember { mutableStateOf(false) }

    val destino = destinos.first { it.id == destinoId }
    val nombreValido = nombre.trim().length >= 3
    val correoValido = correoRemotoRegex.matches(correo.trim())
    val formularioValido = nombreValido && correoValido && fechaViaje.isNotBlank()
    val cotizacion = calcularCotizacion(destino, plan, adultos, ninos)

    Dialog(
        onDismissRequest = { if (!guardando) onVolver() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Image(
                            painter = painterResource(id = destino.imagen),
                            contentDescription = destino.nombre,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(12.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                                .clickable(enabled = !guardando) { onVolver() }
                        ) {
                            Text(
                                text = "←",
                                color = AzulOceano,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                        Text(
                            text = if (reserva == null) "Nueva reserva en la nube" else "Editar reserva en la nube",
                            color = Turquesa,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = destino.nombre,
                            color = AzulOceano,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${destino.pais} · ${destino.precioTexto} por persona · ${destino.duracion}",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )

                        TituloSeccion("Destino")
                        Box {
                            OutlinedButton(
                                onClick = { menuDestinoAbierto = true },
                                border = BorderStroke(1.dp, AzulOceano),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulOceano),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cambiar destino · ${destino.nombre}, ${destino.pais}")
                            }
                            DropdownMenu(
                                expanded = menuDestinoAbierto,
                                onDismissRequest = { menuDestinoAbierto = false }
                            ) {
                                destinos.forEach { opcion ->
                                    DropdownMenuItem(
                                        text = { Text("${opcion.nombre}, ${opcion.pais}") },
                                        onClick = {
                                            destinoId = opcion.id
                                            menuDestinoAbierto = false
                                        }
                                    )
                                }
                            }
                        }

                        TituloSeccion("Datos del titular")
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            label = { Text("Nombre completo") },
                            singleLine = true,
                            isError = nombre.isNotEmpty() && !nombreValido,
                            supportingText = {
                                if (nombre.isNotEmpty() && !nombreValido) Text("Escribe al menos 3 letras")
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = coloresCampo(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = correo,
                            onValueChange = { correo = it },
                            label = { Text("Correo electrónico") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            isError = correo.isNotEmpty() && !correoValido,
                            supportingText = {
                                if (correo.isNotEmpty() && !correoValido) {
                                    Text("Escribe un correo válido, por ejemplo nombre@correo.com")
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = coloresCampo(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        TituloSeccion("Fecha del viaje")
                        SelectorFechaViaje(
                            fechaSeleccionada = fechaViaje,
                            onFechaSeleccionada = { fechaViaje = it }
                        )

                        TituloSeccion("Viajeros")
                        ContadorViajeros(
                            etiqueta = "Adultos",
                            detalle = "Precio completo",
                            cantidad = adultos,
                            minimo = 1,
                            maximo = 10,
                            onMenos = { adultos-- },
                            onMas = { adultos++ }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ContadorViajeros(
                            etiqueta = "Niños",
                            detalle = "Pagan el 50%",
                            cantidad = ninos,
                            minimo = 0,
                            maximo = 10,
                            onMenos = { ninos-- },
                            onMas = { ninos++ }
                        )

                        TituloSeccion("Plan")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Plan.entries.forEach { opcion ->
                                CategoriaChip(
                                    texto = opcion.etiqueta,
                                    activa = plan == opcion,
                                    onClick = { plan = opcion }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Precio base × ${plan.multiplicador}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )

                        TituloSeccion("Notas especiales (opcional)")
                        OutlinedTextField(
                            value = notas,
                            onValueChange = { notas = it },
                            label = { Text("Ej. Equipaje extra, habitación doble, dieta") },
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            colors = coloresCampo(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        TituloSeccion("Resumen")
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                FilaResumen("Subtotal", formatoPrecio(cotizacion.subtotal))
                                Spacer(modifier = Modifier.height(8.dp))
                                if (cotizacion.descuento > 0) {
                                    FilaResumen(
                                        etiqueta = "Descuento de grupo (10%)",
                                        valor = "-${formatoPrecio(cotizacion.descuento)}",
                                        colorValor = VerdeMontana
                                    )
                                } else {
                                    Text(
                                        text = "Con 4 o más viajeros obtienes 10% de descuento.",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                FilaResumen(
                                    etiqueta = "Total",
                                    valor = formatoPrecio(cotizacion.total),
                                    colorValor = NaranjaAtardecer,
                                    destacado = true
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                Button(
                    onClick = {
                        onGuardar(
                            ReservaRemota(
                                id = reserva?.id.orEmpty(),
                                destinoId = destinoId,
                                nombre = nombre.trim(),
                                correo = correo.trim(),
                                adultos = adultos,
                                ninos = ninos,
                                plan = plan.name,
                                total = cotizacion.total,
                                fechaViaje = fechaViaje,
                                notas = notas.trim()
                            )
                        )
                    },
                    enabled = formularioValido && !guardando,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NaranjaAtardecer,
                        disabledContainerColor = NaranjaAtardecer.copy(alpha = 0.4f),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .height(52.dp)
                ) {
                    if (guardando) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            text = if (reserva == null) "Confirmar reserva" else "Guardar cambios",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun etiquetaPlan(plan: String): String =
    Plan.entries.firstOrNull { it.name == plan }?.etiqueta ?: Plan.BASICO.etiqueta
