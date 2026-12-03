package com.example.aterrizar_app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aterrizar_app.model.ClimaActual
import com.example.aterrizar_app.ui.theme.AzulOceano
import com.example.aterrizar_app.ui.theme.NaranjaAtardecer
import com.example.aterrizar_app.ui.theme.Turquesa
import com.example.aterrizar_app.ui.viewmodel.ClimaUiState
import java.util.Locale

@Composable
fun ClimaDestinoCard(
    localidad: String,
    state: ClimaUiState,
    onReintentar: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🌤 Clima actual · $localidad",
                color = AzulOceano,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            when {
                state.cargando -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Turquesa
                    )
                    Text("Consultando el clima…", color = AzulOceano)
                }
                state.error != null -> {
                    Text(state.error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onReintentar) {
                        Text("Reintentar", color = AzulOceano)
                    }
                }
                state.clima == null -> {
                    Text(
                        "No hay datos del clima disponibles para este destino.",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )
                    TextButton(onClick = onReintentar) {
                        Text("Consultar de nuevo", color = AzulOceano)
                    }
                }
                else -> ClimaActualContenido(state.clima)
            }
            Text(
                text = "Condiciones actuales; pueden cambiar para la fecha de tu viaje.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Fuente: Open-Meteo",
                    modifier = Modifier.clickable { uriHandler.openUri("https://open-meteo.com/") },
                    color = Turquesa,
                    style = MaterialTheme.typography.labelSmall.copy(
                        textDecoration = TextDecoration.Underline
                    )
                )
                Text(
                    text = " · Datos adaptados (CC BY 4.0)",
                    modifier = Modifier.clickable {
                        uriHandler.openUri("https://creativecommons.org/licenses/by/4.0/")
                    },
                    color = Turquesa,
                    style = MaterialTheme.typography.labelSmall.copy(
                        textDecoration = TextDecoration.Underline
                    )
                )
            }
        }
    }
}

@Composable
private fun ClimaActualContenido(clima: ClimaActual) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = iconoClima(clima.codigoTiempo),
            fontSize = 42.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column {
            Text(
                text = "${clima.temperatura.toInt()} °C",
                color = NaranjaAtardecer,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = descripcionClima(clima.codigoTiempo),
                color = AzulOceano,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
    Spacer(Modifier.height(2.dp))
    Text(
        text = "Sensación ${clima.sensacionTermica.toInt()} °C  ·  Humedad ${clima.humedad}%  ·  Viento ${String.format(Locale.getDefault(), "%.0f", clima.velocidadViento)} km/h",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
        style = MaterialTheme.typography.bodyMedium
    )
    if (clima.horaConsulta.isNotBlank()) {
        Text(
            text = "Actualizado: ${clima.horaConsulta.replace('T', ' ')}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

private fun iconoClima(codigo: Int): String = when (codigo) {
    0 -> "☀️"
    1, 2 -> "🌤️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..67 -> "🌦️"
    in 71..77, 85, 86 -> "❄️"
    in 80..82 -> "🌧️"
    in 95..99 -> "⛈️"
    else -> "🌡️"
}

private fun descripcionClima(codigo: Int): String = when (codigo) {
    0 -> "Despejado"
    1 -> "Mayormente despejado"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Con neblina"
    51, 53, 55 -> "Llovizna"
    56, 57 -> "Llovizna helada"
    61, 63, 65 -> "Lluvia"
    66, 67 -> "Lluvia helada"
    71, 73, 75, 77 -> "Nieve"
    80, 81, 82 -> "Chubascos"
    85, 86 -> "Chubascos de nieve"
    95, 96, 99 -> "Tormenta"
    else -> "Estado del tiempo no disponible"
}
