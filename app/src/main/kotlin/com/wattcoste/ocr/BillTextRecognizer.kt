package com.wattcoste.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

/** Extrae el texto de una imagen (la foto de una factura). */
fun interface BillTextRecognizer {
    /** Devuelve el texto reconocido en la imagen [uri], línea a línea. */
    suspend fun recognize(uri: Uri): String
}

/**
 * Reconocimiento de texto con ML Kit en el propio dispositivo: la imagen no sale del móvil y
 * funciona sin conexión, porque el modelo latino va incluido en la app.
 */
class MlKitBillTextRecognizer @Inject constructor(@ApplicationContext private val context: Context) :
    BillTextRecognizer {
    override suspend fun recognize(uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val pieces = recognizer.process(image).await().textBlocks
                .flatMap { block -> block.lines }
                .mapNotNull { line ->
                    val box = line.boundingBox ?: return@mapNotNull null
                    TextPiece(line.text, box.left, box.top, box.bottom)
                }
            TextRows.join(pieces)
        } finally {
            recognizer.close()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class OcrModule {
    @Binds
    @Singleton
    abstract fun bindBillTextRecognizer(impl: MlKitBillTextRecognizer): BillTextRecognizer
}
