package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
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
 * privately inside app internal storage using compact WebP compression so images stay crisp
 * with minimal storage/RAM footprint. Reads legacy .jpg files seamlessly if present.
 */
class CaptainDocsStore(context: Context) {
    private val docsDir: File = File(context.applicationContext.filesDir, "captain_docs").apply {
        if (!exists()) mkdirs()
    }

    private fun webpFileFor(slot: CaptainDocSlot): File = File(docsDir, "${slot.fileKey}.webp")
    private fun legacyJpgFileFor(slot: CaptainDocSlot): File = File(docsDir, "${slot.fileKey}.jpg")

    private fun existingFileFor(slot: CaptainDocSlot): File? {
        val webp = webpFileFor(slot)
        if (webp.exists() && webp.length() > 0L) return webp
        val jpg = legacyJpgFileFor(slot)
        if (jpg.exists() && jpg.length() > 0L) return jpg
        return null
    }

    private val webpCompressFormat: Bitmap.CompressFormat
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    suspend fun loadSummary(): CaptainDocsSummary = withContext(Dispatchers.IO) {
        val slots = linkedSetOf<CaptainDocSlot>()
        val previews = linkedMapOf<CaptainDocSlot, Bitmap>()
        CaptainDocSlot.entries.forEach { slot ->
            val file = existingFileFor(slot)
            if (file != null) {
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
            val target = webpFileFor(slot)
            FileOutputStream(target).use { out ->
                scaled.compress(webpCompressFormat, 80, out)
            }
            // Remove superseded legacy JPEG if present
            legacyJpgFileFor(slot).takeIf { it.exists() }?.delete()
            decodeSampledBitmap(target, 480) ?: scaled
        }
    }

    suspend fun clearAll(): Unit = withContext(Dispatchers.IO) {
        runCatching {
            CaptainDocSlot.entries.forEach { slot ->
                webpFileFor(slot).takeIf { it.exists() }?.delete()
                legacyJpgFileFor(slot).takeIf { it.exists() }?.delete()
            }
        }
    }

    suspend fun saveFromUri(context: Context, slot: CaptainDocSlot, uri: Uri): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = decodeSampledFromUri(context, uri, 1080)
                ?: throw IllegalStateException("Could not read selected image.")
            val scaled = scaleDown(raw, 1080)
            val target = webpFileFor(slot)
            FileOutputStream(target).use { out ->
                scaled.compress(webpCompressFormat, 80, out)
            }
            legacyJpgFileFor(slot).takeIf { it.exists() }?.delete()
            decodeSampledBitmap(target, 480) ?: scaled
        }
    }

    suspend fun remove(slot: CaptainDocSlot) = withContext(Dispatchers.IO) {
        webpFileFor(slot).takeIf { it.exists() }?.delete()
        legacyJpgFileFor(slot).takeIf { it.exists() }?.delete()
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

    private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, reqMax: Int): Int {
        var sample = 1
        while (rawWidth / sample > reqMax * 2 || rawHeight / sample > reqMax * 2) {
            sample *= 2
        }
        return sample
    }

    private fun decodeSampledFromUri(context: Context, uri: Uri, reqMax: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqMax)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
    }

    private fun decodeSampledBitmap(file: File, reqMax: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqMax)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    suspend fun encodeVehiclePhotoFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = decodeSampledFromUri(context, uri, 480)
                ?: throw IllegalStateException("Could not read selected vehicle image.")
            encodeVehiclePhotoBitmap(raw)
        }
    }

    fun encodeVehiclePhotoBitmap(source: Bitmap): String {
        var maxDim = 400
        val qualities = listOf(72, 60, 48, 36)
        while (maxDim >= 180) {
            val scaled = scaleDown(source, maxDim)
            for (q in qualities) {
                val out = ByteArrayOutputStream()
                scaled.compress(webpCompressFormat, q, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val uri = "data:image/webp;base64,$b64"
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
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }.getOrNull()
        }
    }
}
