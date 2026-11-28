package com.trama.fynova.data.logo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Guarda los logotipos elegidos por el usuario en el almacenamiento privado de la app.
 * El selector de fotos entrega URIs temporales, así que se copia una versión reducida (256 px).
 */
class LogoStorage(context: Context) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "logos")

    /** Copia la imagen y devuelve la ruta absoluta del archivo, o null si no se pudo leer. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val sample = generateSequence(1) { it * 2 }.first { maxOf(bounds.outWidth, bounds.outHeight) / it <= MAX_SIZE * 2 }
            val decoded = appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null
            val side = minOf(decoded.width, decoded.height)
            val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
            val scaled = Bitmap.createScaledBitmap(square, minOf(side, MAX_SIZE), minOf(side, MAX_SIZE), true)
            dir.mkdirs()
            val file = File(dir, "${UUID.randomUUID()}.png")
            file.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        }.getOrNull()
    }

    /** Borra un logotipo propio; ignora rutas que no estén en la carpeta de logos. */
    suspend fun delete(path: String?) = withContext(Dispatchers.IO) {
        if (path == null) return@withContext
        val file = File(path)
        if (file.parentFile?.canonicalPath == dir.canonicalPath) file.delete()
    }

    /** Guarda un PNG ya reducido (p. ej. leído de una copia de seguridad) y devuelve su ruta. */
    suspend fun saveBytes(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val file = File(dir, "${UUID.randomUUID()}.png")
        file.writeBytes(bytes)
        file.absolutePath
    }

    /** Copia un logotipo propio a un archivo nuevo (para duplicar una suscripción sin compartir la imagen); null si no existe. */
    suspend fun copy(path: String): String? = withContext(Dispatchers.IO) {
        val source = File(path).takeIf { it.isFile && it.parentFile?.canonicalPath == dir.canonicalPath } ?: return@withContext null
        dir.mkdirs()
        val target = File(dir, "${UUID.randomUUID()}.png")
        source.copyTo(target)
        target.absolutePath
    }

    /** Contenido de un logotipo propio, o null si el archivo ya no existe. */
    suspend fun readBytes(path: String): ByteArray? = withContext(Dispatchers.IO) {
        File(path).takeIf { it.isFile && it.parentFile?.canonicalPath == dir.canonicalPath }?.readBytes()
    }

    private companion object {
        const val MAX_SIZE = 256
    }
}
