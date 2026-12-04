package com.example.aterrizar_app.camera

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class FotoEquipajeStorage(context: Context) {
    private val appContext = context.applicationContext

    suspend fun guardarFotoTemporal(archivoTemporal: File, reservaId: Int): String =
        withContext(Dispatchers.IO) {
            val directorioTemporal = File(appContext.cacheDir, DIRECTORIO_TEMPORAL).canonicalFile
            check(archivoTemporal.canonicalFile.parentFile == directorioTemporal) {
                "El archivo temporal de la foto no es válido."
            }
            check(archivoTemporal.isFile && archivoTemporal.length() > 0L) {
                "La cámara no generó una foto válida."
            }
            val directorio = directorioFotos()
            check(directorio.exists() || directorio.mkdirs()) {
                "No se pudo crear el almacenamiento de fotos."
            }
            val archivoFinal = File(
                directorio,
                "equipaje_${reservaId}_${UUID.randomUUID()}.jpg"
            )
            try {
                archivoTemporal.copyTo(archivoFinal, overwrite = false)
                check(archivoTemporal.delete()) { "No se pudo completar el guardado de la foto." }
                archivoFinal.absolutePath
            } catch (error: Exception) {
                archivoFinal.delete()
                throw error
            }
        }

    suspend fun eliminarFoto(ruta: String?) {
        withContext(Dispatchers.IO) {
            if (ruta.isNullOrBlank()) return@withContext
            runCatching {
                val directorio = directorioFotos().canonicalFile
                val archivo = File(ruta).canonicalFile
                if (archivo.parentFile == directorio && archivo.isFile) {
                    archivo.delete()
                }
            }
        }
    }

    suspend fun eliminarTemporal(archivo: File) = withContext(Dispatchers.IO) {
        val directorio = File(appContext.cacheDir, DIRECTORIO_TEMPORAL).canonicalFile
        val temporal = archivo.canonicalFile
        if (temporal.parentFile == directorio && temporal.isFile) {
            temporal.delete()
        }
    }

    private fun directorioFotos() = File(appContext.filesDir, DIRECTORIO_FOTOS)

    private companion object {
        const val DIRECTORIO_FOTOS = "fotos_equipaje"
        const val DIRECTORIO_TEMPORAL = "capturas_equipaje"
    }
}
