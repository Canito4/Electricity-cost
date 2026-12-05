package com.wattcoste.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Utilidades para compartir un resultado con otras apps (texto o imagen PNG). */
object ShareHelper {

    /** Abre el selector de Android para compartir [text]. */
    fun shareText(context: Context, text: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    /**
     * Guarda [bitmap] como PNG en la caché de la app y lo comparte mediante un `FileProvider`
     * (no hace falta ningún permiso de almacenamiento).
     */
    suspend fun shareImage(context: Context, bitmap: Bitmap, chooserTitle: String) {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }
            File(dir, "wattcoste_resultado.png").also { file ->
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private const val SHARED_DIR = "shared"
    private const val PNG_QUALITY = 100
}
