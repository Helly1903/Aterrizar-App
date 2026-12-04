package com.example.aterrizar_app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aterrizar_app.ui.theme.Arena
import com.example.aterrizar_app.ui.theme.AzulOceano
import com.example.aterrizar_app.ui.theme.NaranjaAtardecer
import com.example.aterrizar_app.ui.theme.Turquesa
import com.example.aterrizar_app.ui.viewmodel.AuthUiState

private val correoRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

@Composable
fun LoginScreen(
    state: AuthUiState,
    onIniciarSesion: (String, String) -> Unit,
    onRegistrar: (String, String) -> Unit
) {
    var mostrandoRegistro by remember { mutableStateOf(false) }
    var correo by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var confirmarContrasena by remember { mutableStateOf("") }

    val correoValido = correoRegex.matches(correo.trim())
    val contrasenaValida = contrasena.length >= 6
    val formularioValido = correoValido && contrasenaValida &&
            (!mostrandoRegistro || contrasena == confirmarContrasena)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Arena)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("✈️", fontSize = 42.sp)
                Text(
                    text = "Aterrizar CO",
                    color = AzulOceano,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (mostrandoRegistro) "Crea tu cuenta para organizar tus viajes" else "Ingresa para ver tus viajes",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    isError = correo.isNotEmpty() && !correoValido,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(16.dp),
                    colors = coloresCamposAcceso(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = { contrasena = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = contrasena.isNotEmpty() && !contrasenaValida,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(16.dp),
                    colors = coloresCamposAcceso(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (mostrandoRegistro) {
                    OutlinedTextField(
                        value = confirmarContrasena,
                        onValueChange = { confirmarContrasena = it },
                        label = { Text("Confirmar contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = confirmarContrasena.isNotEmpty() && contrasena != confirmarContrasena,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(16.dp),
                        colors = coloresCamposAcceso(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Usa al menos 6 caracteres.",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    if (confirmarContrasena.isNotEmpty() && contrasena != confirmarContrasena) {
                        Text(
                            text = "Las contraseñas no coinciden.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.align(Alignment.Start)
                        )
                    }
                }

                state.error?.let { mensaje ->
                    Text(
                        text = mensaje,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        if (mostrandoRegistro) onRegistrar(correo.trim(), contrasena)
                        else onIniciarSesion(correo.trim(), contrasena)
                    },
                    enabled = formularioValido && !state.cargando,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AzulOceano,
                        disabledContainerColor = AzulOceano.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (state.cargando) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            if (mostrandoRegistro) "Crear cuenta" else "Iniciar sesión",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    enabled = !state.cargando,
                    onClick = {
                        mostrandoRegistro = !mostrandoRegistro
                        confirmarContrasena = ""
                    }
                ) {
                    Text(
                        text = if (mostrandoRegistro) "Ya tengo una cuenta · Iniciar sesión" else "¿No tienes cuenta? Regístrate",
                        color = Turquesa
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "¿Y tú, dónde quieres viajar hoy?",
                    color = NaranjaAtardecer,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun coloresCamposAcceso() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = Turquesa,
    unfocusedBorderColor = Turquesa.copy(alpha = 0.62f),
    focusedLabelColor = AzulOceano,
    cursorColor = AzulOceano
)
