package com.example.system

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.model.BundledComplicationFont
import com.example.model.TextComplicationWeight
import com.example.model.TextNameComplicationConfig
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class ImportedCustomFontInfo(
    val path: String,
    val displayName: String
)

/**
 * Reliable internal-storage helper and Compose font resolver for decorative multi-complications
 * (Image/Photo, Text/Name, and Combined Badge avatars).
 *
 * - Copies user-picked gallery images into `context.filesDir` keyed by instance ID so images
 *   persist across reboots without relying on temporary URI grants.
 * - Copies user-picked `.ttf`/`.otf` fonts into `context.filesDir/fonts/`, validates them via
 *   magic-byte + `Typeface.createFromFile(...)` checks, and cleans up deleted/unused files.
 */
object DecorativeComplicationStorage {

    private const val FONTS_SUBDIR = "fonts"
    private const val MAX_FONT_BYTES = 16L * 1024L * 1024L // 16 MB safety guard
    private const val MAX_IMAGE_BYTES = 24L * 1024L * 1024L // 24 MB safety guard

    private val customTypefaceCache = ConcurrentHashMap<String, FontFamily>()
    private val bundledFontCache = ConcurrentHashMap<Pair<BundledComplicationFont, Int>, FontFamily>()

    fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return cleaned.ifBlank { "default" }.take(64)
    }

    /**
     * Copies a user-selected image URI (JPG, PNG, WebP) into internal storage (`context.filesDir`)
     * with a deterministic filename tied to [instanceId] (e.g., `comp_img_<instanceId>.png`).
     * Deletes any previous extension variants for the same instance ID before saving.
     */
    fun copyImageFromUri(
        context: Context,
        uri: Uri,
        instanceId: String,
        isBadgeAvatar: Boolean = false
    ): Result<String> {
        return runCatching {
            val safeId = sanitizeId(instanceId)
            val prefix = if (isBadgeAvatar) "comp_badge_img_" else "comp_img_"
            val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            val ext = when {
                mime.contains("webp") -> "webp"
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                else -> "png"
            }

            val tempFile = File(context.filesDir, "${prefix}${safeId}_tmp.$ext")
            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_IMAGE_BYTES) {
                            throw IllegalArgumentException("Image file is too large")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: throw IllegalArgumentException("Unable to read selected image")

            if (totalBytes <= 0L) {
                tempFile.delete()
                throw IllegalArgumentException("Selected image is empty")
            }

            // Validate image decodability via bounds decode
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                tempFile.delete()
                throw IllegalArgumentException("Unsupported or corrupt image file")
            }

            // Remove any previous extension variant for this instance
            listOf("png", "jpg", "jpeg", "webp").forEach { oldExt ->
                val oldFile = File(context.filesDir, "${prefix}${safeId}.$oldExt")
                if (oldFile.exists()) {
                    runCatching { oldFile.delete() }
                }
            }

            val finalFile = File(context.filesDir, "${prefix}${safeId}.$ext")
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            finalFile.absolutePath
        }
    }

    /**
     * Deletes a previously saved internal image file safely (strictly confined to `context.filesDir`).
     */
    fun deleteInternalFileIfManaged(context: Context?, path: String?): Boolean {
        if (context == null || path.isNullOrBlank()) return false
        return runCatching {
            val target = File(path).canonicalFile
            val root = context.filesDir.canonicalFile
            if (target.path.startsWith(root.path + File.separator) && target.exists() && target.isFile) {
                customTypefaceCache.remove(path)
                target.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Copies a user-selected `.ttf` or `.otf` font file into `context.filesDir/fonts/` and
     * validates it with magic-byte inspection plus `Typeface.createFromFile(...)`.
     */
    fun importCustomFontFromUri(
        context: Context,
        uri: Uri,
        instanceId: String
    ): Result<ImportedCustomFontInfo> {
        return runCatching {
            val rawDisplayName = resolveDisplayName(context, uri) ?: "custom_font.ttf"
            val ext = rawDisplayName.substringAfterLast('.', "").lowercase()
            val resolvedExt = when (ext) {
                "ttf", "otf" -> ext
                else -> "ttf"
            }
            val baseStem = rawDisplayName
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .trim('_')
                .ifBlank { "custom_font" }
                .take(40)
            val safeId = sanitizeId(instanceId)
            val fontsDir = File(context.filesDir, FONTS_SUBDIR).apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(
                fontsDir,
                "font_${safeId}_${System.currentTimeMillis()}_${baseStem}.$resolvedExt"
            )

            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FONT_BYTES) {
                            throw IllegalArgumentException("Font file is too large (max 16 MB)")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: throw IllegalArgumentException("Unable to read selected font file")

            if (!validateFontFile(destFile)) {
                destFile.delete()
                throw IllegalArgumentException("Invalid or corrupt font file (.ttf / .otf required)")
            }

            val cleanDisplayName = if (rawDisplayName.endsWith(".ttf", ignoreCase = true) ||
                rawDisplayName.endsWith(".otf", ignoreCase = true)
            ) {
                rawDisplayName
            } else {
                "$baseStem.$resolvedExt"
            }

            ImportedCustomFontInfo(
                path = destFile.absolutePath,
                displayName = cleanDisplayName
            )
        }
    }

    /**
     * Validates that [file] has a valid TrueType / OpenType SFNT header and loads via
     * `Typeface.createFromFile(...)` without throwing or falling back to a broken handle.
     */
    fun validateFontFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 12L) return false
        val header = ByteArray(4)
        val read = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        if (read < 4) return false

        val isTrueType = header[0] == 0x00.toByte() &&
            header[1] == 0x01.toByte() &&
            header[2] == 0x00.toByte() &&
            header[3] == 0x00.toByte()
        val tag = String(header, Charsets.US_ASCII)
        val isOpenTypeOrCollection = tag == "OTTO" || tag == "true" || tag == "typ1" || tag == "ttcf"
        if (!isTrueType && !isOpenTypeOrCollection) return false

        return runCatching {
            val tf = Typeface.createFromFile(file)
            tf != null
        }.getOrDefault(false)
    }

    /**
     * Deletes a managed custom font file from `filesDir/fonts/` only if no remaining complication
     * instance still references it.
     */
    fun deleteCustomFontIfUnused(
        context: Context?,
        path: String?,
        activeReferencedPaths: Set<String>
    ): Boolean {
        if (context == null || path.isNullOrBlank()) return false
        if (path in activeReferencedPaths) return false
        return runCatching {
            val target = File(path).canonicalFile
            val fontsRoot = File(context.filesDir, FONTS_SUBDIR).canonicalFile
            if (target.path.startsWith(fontsRoot.path + File.separator) && target.exists() && target.isFile) {
                customTypefaceCache.remove(path)
                target.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Lists all valid font files currently stored in `context.filesDir/fonts/` so users can also
     * re-select previously imported custom fonts across instances.
     */
    fun listImportedFonts(context: Context): List<ImportedCustomFontInfo> {
        val fontsDir = File(context.filesDir, FONTS_SUBDIR)
        if (!fontsDir.exists() || !fontsDir.isDirectory) return emptyList()
        return fontsDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".ttf", true) || it.name.endsWith(".otf", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val pretty = file.name.replace(Regex("^font_[^_]+_\\d+_"), "").ifBlank { file.name }
                ImportedCustomFontInfo(path = file.absolutePath, displayName = pretty)
            }
            ?: emptyList()
    }

    /**
     * Resolves a bundled Google Font (from `res/font/`) into a Compose [FontFamily].
     * On API 26+, applies true variable font `wght` axis settings for crisp Normal/Medium/Bold.
     */
    @OptIn(ExperimentalTextApi::class)
    fun resolveBundledFontFamily(
        font: BundledComplicationFont,
        weight: TextComplicationWeight = TextComplicationWeight.NORMAL
    ): FontFamily {
        if (font == BundledComplicationFont.DEFAULT) return FontFamily.Default
        val resId = bundledFontResId(font) ?: return FontFamily.Default
        val cacheKey = font to weight.numericWeight
        return bundledFontCache.getOrPut(cacheKey) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                FontFamily(
                    Font(
                        resId = resId,
                        weight = FontWeight(weight.numericWeight),
                        variationSettings = FontVariation.Settings(
                            FontVariation.weight(weight.numericWeight)
                        )
                    )
                )
            } else {
                FontFamily(
                    Font(resId = resId, weight = FontWeight(weight.numericWeight))
                )
            }
        }
    }

    /**
     * Resolves the effective Compose [FontFamily] for a [TextNameComplicationConfig], falling back
     * gracefully to [FontFamily.Default] if a custom font file is missing or unreadable.
     */
    fun resolveFontFamily(config: TextNameComplicationConfig): FontFamily {
        if (config.usingCustomFont) {
            val path = config.customFontPath
            if (!path.isNullOrBlank()) {
                val cached = customTypefaceCache[path]
                if (cached != null) return cached
                val file = File(path)
                if (file.exists() && file.isFile) {
                    val loaded = runCatching {
                        val tf = Typeface.createFromFile(file)
                        if (tf != null) FontFamily(tf) else null
                    }.getOrNull()
                    if (loaded != null) {
                        customTypefaceCache[path] = loaded
                        return loaded
                    }
                }
            }
            return FontFamily.Default
        }
        return resolveBundledFontFamily(
            font = BundledComplicationFont.fromId(config.fontId),
            weight = config.fontWeight
        )
    }

    fun resolveComposeFontWeight(weight: TextComplicationWeight): FontWeight = when (weight) {
        TextComplicationWeight.NORMAL -> FontWeight.Normal
        TextComplicationWeight.MEDIUM -> FontWeight.Medium
        TextComplicationWeight.BOLD -> FontWeight.Bold
    }

    private fun bundledFontResId(font: BundledComplicationFont): Int? = when (font) {
        BundledComplicationFont.DEFAULT -> null
        BundledComplicationFont.INTER -> R.font.inter
        BundledComplicationFont.PLUS_JAKARTA_SANS -> R.font.plus_jakarta_sans
        BundledComplicationFont.DM_SANS -> R.font.dm_sans
        BundledComplicationFont.OUTFIT -> R.font.outfit
        BundledComplicationFont.SPACE_GROTESK -> R.font.space_grotesk
        BundledComplicationFont.MANROPE -> R.font.manrope
        BundledComplicationFont.ROBOTO -> R.font.roboto
        BundledComplicationFont.JETBRAINS_MONO -> R.font.jetbrains_mono
        BundledComplicationFont.IBM_PLEX_MONO -> R.font.ibm_plex_mono
        BundledComplicationFont.BARLOW_CONDENSED -> R.font.barlow_condensed
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
