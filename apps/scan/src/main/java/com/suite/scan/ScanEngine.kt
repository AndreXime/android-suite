package com.suite.scan

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.content.Context
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class ScanEngine {
    private val barcodes = BarcodeScanning.getClient()
    private val text = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun scanBarcodes(
        image: InputImage,
        onFound: (Barcode) -> Unit,
        onEmpty: () -> Unit,
        onDone: () -> Unit,
    ) {
        barcodes.process(image)
            .addOnSuccessListener { found ->
                val barcode = found.firstOrNull { !it.rawValue.isNullOrBlank() }
                if (barcode != null) onFound(barcode) else onEmpty()
            }
            .addOnFailureListener { onEmpty() }
            .addOnCompleteListener { onDone() }
    }

    fun recognizeText(
        image: InputImage,
        onText: (String) -> Unit,
        onFailed: () -> Unit,
        onDone: () -> Unit,
    ) {
        text.process(image)
            .addOnSuccessListener { result -> onText(result.text.trim()) }
            .addOnFailureListener { onFailed() }
            .addOnCompleteListener { onDone() }
    }

    fun close() {
        barcodes.close()
        text.close()
    }
}

fun ImageProxy.toUprightBitmap(): Bitmap {
    val bitmap = toBitmap()
    val rotation = imageInfo.rotationDegrees
    if (rotation == 0) return bitmap
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

fun decodeGalleryBitmap(context: Context, uri: Uri): Bitmap {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val largest = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
        decoder.setTargetSampleSize(Integer.highestOneBit((largest / 1280).coerceAtLeast(1)))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = true
    }
}
