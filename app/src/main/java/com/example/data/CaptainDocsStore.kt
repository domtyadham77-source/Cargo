package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

enum class CaptainDocSlot(
    val fileKey: String,
    val title: String,
    val subtitle: String,
    val isSelfie: Boolean = false
) {
    SELFIE(
        fileKey = "selfie",
        title = "Captain Selfie",
        subtitle = "Clear face photo or upload from gallery",
        isSelfie = true
    ),
    ID_FRONT(
        fileKey = "id_front",
        title = "National ID · Front",
        subtitle = "Front side of your ID card"
    ),
    ID_BACK(
        fileKey = "id_back",
        title = "National ID · Back",
        subtitle = "Back side of your ID card"
    ),
    LICENSE_FRONT(
        fileKey = "license_front",
        title = "Vehicle License · Front",
        subtitle = "Front side of car license"
    ),
    LICENSE_BACK(
        fileKey = "license_back",
        title = "Vehicle License · Back",
        subtitle = "Back side of car license"
    )
}

data class CaptainDocsSummary(
    val uploadedSlots: Set<CaptainDocSlot> = emptySet(),
    val previews: Map<CaptainDocSlot, Bitmap> = emptyMap()
) {
    val count: Int get() = uploadedSlots.size
    val total: Int get() = CaptainDocSlot.entries.size
    val allUploaded: Boolean get() = count == total
    val hasSelfie: Boolean get() = CaptainDocSlot.SELFIE in uploadedSlots
    val hasIdFront: Boolean get() = CaptainDocSlot.ID_FRONT in uploadedSlots
    val hasIdBack: Boolean get() = CaptainDocSlot.ID_BACK in uploadedSlots
    val hasLicenseFront: Boolean get() = CaptainDocSlot.LICENSE_FRONT in uploadedSlots
    val hasLicenseBack: Boolean get() = CaptainDocSlot.LICENSE_BACK in uploadedSlots
}

/**
 * Stores Captain onboarding photos (National ID front/back, Vehicle License front/back, Selfie)
 * privately inside app internal storage with compressed JPEG resizing so images load quickly
 * and never bloat Firestore documents.
 */
class CaptainDocsStore(context: Context) {
    private val docsDir: File = File(context.applicationContext.filesDir, "captain_docs").apply {
        if (!exists()) mkdirs()
    }

    private fun fileFor(slot: CaptainDocSlot): File = File(docsDir, "${slot.fileKey}.jpg")

    suspend fun loadSummary(): CaptainDocsSummary = withContext(Dispatchers.IO) {
        val slots = linkedSetOf<CaptainDocSlot>()
        val previews = linkedMapOf<CaptainDocSlot, Bitmap>()
        CaptainDocSlot.entries.forEach { slot ->
            val file = fileFor(slot)
            if (file.exists() && file.length() > 0L) {
                val bmp = decodeSampledBitmap(file, 480)
                if (bmp != null) {
                    slots.add(slot)
                    previews[slot] = bmp
                }
            }
        }
        CaptainDocsSummary(slots, previews)
    }

    suspend fun saveBitmap(slot: CaptainDocSlot, bitmap: Bitmap): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val scaled = scaleDown(bitmap, 1080)
            FileOutputStream(fileFor(slot)).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            decodeSampledBitmap(fileFor(slot), 480) ?: scaled
        }
    }

    suspend fun clearAll(): Unit = withContext(Dispatchers.IO) {
        runCatching {
            CaptainDocSlot.entries.forEach { slot ->
                val f = fileFor(slot)
                if (f.exists()) f.delete()
            }
        }
    }

    suspend fun saveFromUri(context: Context, slot: CaptainDocSlot, uri: Uri): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: throw IllegalStateException("Could not read selected image.")
            val scaled = scaleDown(raw, 1080)
            FileOutputStream(fileFor(slot)).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            decodeSampledBitmap(fileFor(slot), 480) ?: scaled
        }
    }

    suspend fun remove(slot: CaptainDocSlot) = withContext(Dispatchers.IO) {
        val file = fileFor(slot)
        if (file.exists()) file.delete()
    }

    private fun scaleDown(source: Bitmap, maxDim: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDim && height <= maxDim) return source
        val ratio = width.toFloat() / height.toFloat()
        val (targetW, targetH) = if (width >= height) {
            maxDim to (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxDim * ratio).toInt().coerceAtLeast(1) to maxDim
        }
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun decodeSampledBitmap(file: File, reqMax: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > reqMax * 2 || bounds.outHeight / sample > reqMax * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    suspend fun encodeVehiclePhotoFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: throw IllegalStateException("Could not read selected vehicle image.")
            encodeVehiclePhotoBitmap(raw)
        }
    }

    fun encodeVehiclePhotoBitmap(source: Bitmap): String {
        var maxDim = 320
        val qualities = listOf(62, 50, 38, 28)
        while (maxDim >= 180) {
            val scaled = scaleDown(source, maxDim)
            for (q in qualities) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val uri = "data:image/jpeg;base64,$b64"
                if (uri.length <= 38_000) return uri
            }
            maxDim -= 70
        }
        throw IllegalStateException("Image is too large even after compression.")
    }

    companion object {
        fun decodeDataUriBitmap(dataUri: String?): Bitmap? {
            if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image/")) return null
            val comma = dataUri.indexOf(',')
            if (comma <= 0 || comma >= dataUri.length - 1) return null
            return runCatching {
                val bytes = Base64.decode(dataUri.substring(comma + 1), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }
}
