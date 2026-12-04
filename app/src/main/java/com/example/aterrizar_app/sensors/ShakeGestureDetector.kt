package com.example.aterrizar_app.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sqrt

@Composable
fun rememberShakeGesture(
    enabled: Boolean,
    onShake: () -> Unit
): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onShakeActualizado by rememberUpdatedState(onShake)
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val acelerometro = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    DisposableEffect(sensorManager, acelerometro, lifecycleOwner, enabled) {
        if (!enabled || sensorManager == null || acelerometro == null) {
            onDispose { }
        } else {
            var registrado = false
            var ultimaSacudida = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val fuerzaG = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                    val ahora = SystemClock.elapsedRealtime()

                    if (fuerzaG >= UMBRAL_SACUDIDA_G && ahora - ultimaSacudida >= INTERVALO_SACUDIDA_MS) {
                        ultimaSacudida = ahora
                        onShakeActualizado()
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun iniciarLectura() {
                if (!registrado) {
                    registrado = sensorManager.registerListener(
                        listener,
                        acelerometro,
                        SensorManager.SENSOR_DELAY_UI
                    )
                }
            }

            fun detenerLectura() {
                if (registrado) {
                    sensorManager.unregisterListener(listener)
                    registrado = false
                }
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START,
                    Lifecycle.Event.ON_RESUME -> iniciarLectura()

                    Lifecycle.Event.ON_PAUSE,
                    Lifecycle.Event.ON_STOP,
                    Lifecycle.Event.ON_DESTROY -> detenerLectura()

                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                iniciarLectura()
            }

            onDispose {
                detenerLectura()
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    return acelerometro != null
}

private const val UMBRAL_SACUDIDA_G = 2.4f
private const val INTERVALO_SACUDIDA_MS = 1_500L
