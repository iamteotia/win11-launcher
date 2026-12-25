package app.lawnchair.winchair

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages the Windows 10 Mobile style tile-only wallpaper image.
 * Copies the user-selected image into app-private storage (permanent access across reboots),
 * scales it to screen-appropriate dimensions so GPU drawing stays silky smooth at 120Hz,
 * and caches a single shared [ImageBitmap] in memory.
 */
object WinChairTileWallpaper {
    private const val FILE_NAME = "winchair_tile_wallpaper.jpg"
    private const val MAX_DIM_PX = 2160

    @Volatile
    private var cachedKey: String? = null

    @Volatile
    private var cachedBitmap: ImageBitmap? = null

    suspend fun saveFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (bounds.outWidth / sample > MAX_DIM_PX || bounds.outHeight / sample > MAX_DIM_PX) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return@runCatching null

            val rotation = runCatching {
                cr.openInputStream(uri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }

            val scaled = scaleDownIfLarge(rotated, MAX_DIM_PX)
            val outFile = File(context.applicationContext.filesDir, FILE_NAME)
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (scaled !== rotated) rotated.recycle()
            scaled.recycle()

            invalidateCache()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveFromSystemWallpaper(context: Context): String? = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val drawable = wm.drawable ?: return@runCatching null
            val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
            val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 2400
            val scale = (MAX_DIM_PX.toFloat() / maxOf(w, h)).coerceAtMost(1f)
            val targetW = (w * scale).toInt().coerceAtLeast(1)
            val targetH = (h * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)

            val outFile = File(context.applicationContext.filesDir, FILE_NAME)
            FileOutputStream(outFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bmp.recycle()
            invalidateCache()
            outFile.absolutePath
        }.getOrNull()
    }

    fun clear(context: Context) {
        runCatching { File(context.applicationContext.filesDir, FILE_NAME).delete() }
        invalidateCache()
    }

    suspend fun loadImageBitmap(path: String?, version: Long): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        val key = "$path#$version"
        if (cachedKey == key && cachedBitmap != null) {
            return cachedBitmap
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                val bmp = BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 },
                ) ?: return@runCatching null
                val img = bmp.asImageBitmap()
                cachedKey = key
                cachedBitmap = img
                img
            }.getOrNull()
        }
    }

    private fun invalidateCache() {
        cachedKey = null
        cachedBitmap = null
    }

    private fun scaleDownIfLarge(bmp: Bitmap, maxDim: Int): Bitmap {
        val currentMax = maxOf(bmp.width, bmp.height)
        if (currentMax <= maxDim) return bmp
        val factor = maxDim.toFloat() / currentMax.toFloat()
        val w = (bmp.width * factor).toInt().coerceAtLeast(1)
        val h = (bmp.height * factor).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bmp, w, h, true)
    }
}
