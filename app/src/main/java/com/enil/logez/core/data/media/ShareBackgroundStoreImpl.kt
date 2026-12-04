package com.enil.logez.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.enil.logez.core.common.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Big enough to stay sharp in the 1080x1920 export, small enough that a 12+ MP photo never lands whole in memory. */
private const val STORED_LONG_EDGE_TARGET_PX = 2048
private const val STORED_JPEG_QUALITY = 90

@Singleton
class ShareBackgroundStoreImpl
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val logger: AppLogger = AppLogger.NoOp,
    ) : ShareBackgroundStore {
        private val dir: File get() = File(context.filesDir, ShareBackgroundStore.DIR)

        override suspend fun copyToAppStorage(uri: Uri): String? =
            withContext(Dispatchers.IO) {
                dir.mkdirs()
                // A fresh name each time, so a replaced photo is never confused with the old one.
                val relativePath = "${ShareBackgroundStore.DIR}/${UUID.randomUUID()}.jpg"
                val destination = File(context.filesDir, relativePath)
                val stored =
                    runCatching { writeUpright(uri, destination) }
                        .onFailure { logger.e(TAG, "copyToAppStorage failed for $uri", it) }
                        .getOrDefault(false)
                if (!stored) {
                    destination.delete()
                    return@withContext null
                }
                relativePath
            }

        override suspend fun load(relativePath: String): Bitmap? =
            withContext(Dispatchers.IO) {
                val file = resolve(relativePath) ?: return@withContext null
                if (!file.isFile) return@withContext null
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.path, bounds)
                    val options =
                        BitmapFactory.Options().apply {
                            inSampleSize = inSampleSizeFor(bounds.outWidth, bounds.outHeight, STORED_LONG_EDGE_TARGET_PX)
                        }
                    BitmapFactory.decodeFile(file.path, options)
                }.onFailure { logger.e(TAG, "load failed for $relativePath", it) }
                    .getOrNull()
            }

        override suspend fun prune(keep: String?) {
            withContext(Dispatchers.IO) {
                val keepName = keep?.let { resolve(it)?.name }
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.name != keepName) file.delete()
                }
            }
        }

        /** The picked photo, decoded at the smallest power-of-two size that fits, then turned upright. */
        private fun writeUpright(
            uri: Uri,
            destination: File,
        ): Boolean {
            val decoded = decodeDownsampled(uri) ?: return false
            // Re-encoding drops the EXIF block, so its orientation has to be baked into the pixels now:
            // the picker's grant is transient and there is no second chance to read it.
            val upright = decoded.withExifOrientation(readExifOrientation(uri))
            return try {
                destination.outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, STORED_JPEG_QUALITY, it) }
            } finally {
                // withExifOrientation returns the same bitmap when it is already upright.
                if (upright !== decoded) decoded.recycle()
                upright.recycle()
            }
        }

        private fun decodeDownsampled(uri: Uri): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = context.contentResolver.openInputStream(uri) ?: return null
            boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options =
                BitmapFactory.Options().apply {
                    inSampleSize = inSampleSizeFor(bounds.outWidth, bounds.outHeight, STORED_LONG_EDGE_TARGET_PX)
                }
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            return stream.use { BitmapFactory.decodeStream(it, null, options) }
        }

        private fun readExifOrientation(uri: Uri): Int {
            val stream = context.contentResolver.openInputStream(uri) ?: return ExifInterface.ORIENTATION_NORMAL
            return stream.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        }

        /** Null for anything that is not a plain file name inside the share-background folder. */
        private fun resolve(relativePath: String): File? {
            val parts = relativePath.split('/')
            if (parts.size != 2 || parts[0] != ShareBackgroundStore.DIR) return null
            val name = parts[1]
            if (name.isEmpty() || name == "." || name == "..") return null
            return File(dir, name)
        }

        private companion object {
            private const val TAG = "ShareBackgroundStoreImpl"
        }
    }
