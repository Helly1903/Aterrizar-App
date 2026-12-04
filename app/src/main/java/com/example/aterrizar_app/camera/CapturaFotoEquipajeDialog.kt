package com.example.aterrizar_app.camera

import android.content.Context
import android.view.Surface
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.aterrizar_app.ui.theme.AzulOceano
import com.example.aterrizar_app.ui.theme.Arena
import com.example.aterrizar_app.ui.theme.Turquesa
import java.io.File

@Composable
fun CapturaFotoEquipajeDialog(
    reservaId: Int,
    onCerrar: () -> Unit,
    onFotoCapturada: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val displayRotation = LocalView.current.display?.rotation ?: Surface.ROTATION_0
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camaraLista by remember { mutableStateOf(false) }
    var capturando by remember { mutableStateOf(false) }
    var errorCamara by remember { mutableStateOf<String?>(null) }

    val preview = remember {
        Preview.Builder().build().apply {
            setSurfaceProvider { request -> surfaceRequest = request }
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setJpegQuality(CALIDAD_JPEG)
            .setTargetRotation(displayRotation)
            .build()
    }
    androidx.compose.runtime.LaunchedEffect(displayRotation) {
        preview.targetRotation = displayRotation
        imageCapture.targetRotation = displayRotation
    }

    DisposableEffect(context, lifecycleOwner, preview, imageCapture) {
        var disposed = false
        var providerBound: ProcessCameraProvider? = null
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (!disposed) {
                try {
                    val provider = providerFuture.get()
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    if (!provider.hasCamera(selector)) {
                        errorCamara = "Este teléfono no tiene una cámara trasera disponible."
                    } else {
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            imageCapture
                        )
                        providerBound = provider
                        camaraLista = true
                    }
                } catch (_: Exception) {
                    errorCamara = "No se pudo iniciar la cámara. Ciérrala e inténtalo de nuevo."
                }
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            providerBound?.unbind(preview, imageCapture)
        }
    }

    Dialog(
        onDismissRequest = { if (!capturando) onCerrar() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Fotografía de tu equipaje",
                    color = AzulOceano,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Encuadra la maleta que llevarás en este viaje.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodyMedium
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(AzulOceano),
                    contentAlignment = Alignment.Center
                ) {
                    surfaceRequest?.let { request ->
                        if (camaraLista) {
                            CameraXViewfinder(
                                surfaceRequest = request,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (!camaraLista && errorCamara == null) {
                        CircularProgressIndicator(color = Color.White)
                    }
                    errorCamara?.let { error ->
                        Text(
                            text = error,
                            color = Color.White,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onCerrar,
                        enabled = !capturando,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar", color = AzulOceano)
                    }
                    Button(
                        onClick = {
                            val archivo = try {
                                crearArchivoTemporal(context, reservaId)
                            } catch (_: Exception) {
                                errorCamara = "No se pudo preparar el archivo de la foto."
                                return@Button
                            }
                            capturando = true
                            imageCapture.takePicture(
                                ImageCapture.OutputFileOptions.Builder(archivo).build(),
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(
                                        outputFileResults: ImageCapture.OutputFileResults
                                    ) {
                                        capturando = false
                                        onFotoCapturada(archivo)
                                        onCerrar()
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        archivo.delete()
                                        capturando = false
                                        errorCamara = "No se pudo tomar la foto. Inténtalo de nuevo."
                                    }
                                }
                            )
                        },
                        enabled = camaraLista && !capturando,
                        colors = ButtonDefaults.buttonColors(containerColor = Turquesa),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        if (capturando) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.height(20.dp)
                            )
                        } else {
                            Text("Tomar foto")
                        }
                    }
                }
            }
        }
    }
}

private fun crearArchivoTemporal(context: Context, reservaId: Int): File {
    val directorio = File(context.cacheDir, "capturas_equipaje")
    check(directorio.exists() || directorio.mkdirs()) {
        "No se pudo preparar el archivo de la foto."
    }
    return File.createTempFile("reserva_${reservaId}_", ".jpg", directorio)
}

private const val CALIDAD_JPEG = 86
