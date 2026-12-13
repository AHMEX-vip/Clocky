package com.example.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ClockFontItem
import com.example.model.FontSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

class FontManager(private val context: Context) {

    private val customFontsDir: File by lazy {
        File(context.filesDir, "custom_fonts").apply {
            if (!exists()) mkdirs()
        }
    }

    private val packageFontsDir: File by lazy {
        File(context.filesDir, "package_fonts").apply {
            if (!exists()) mkdirs()
        }
    }

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()

    fun getBundledFonts(): List<ClockFontItem> = listOf(
        ClockFontItem(
            id = "bundled_roboto_flex",
            displayName = "Roboto Flex",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.roboto_flex,
            supportsVariableWidth = true,
            supportsVariableWeight = true,
            category = "Variable"
        ),
        ClockFontItem(
            id = "bundled_outfit",
            displayName = "Outfit",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.outfit,
            supportsVariableWidth = false,
            supportsVariableWeight = true,
            category = "One UI Geometric"
        ),
        ClockFontItem(
            id = "bundled_space_grotesk",
            displayName = "Space Grotesk",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.space_grotesk,
            supportsVariableWidth = false,
            supportsVariableWeight = true,
            category = "Tech"
        ),
        ClockFontItem(
            id = "bundled_oswald",
            displayName = "Oswald",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.oswald,
            supportsVariableWidth = false,
            supportsVariableWeight = true,
            category = "Condensed"
        ),
        ClockFontItem(
            id = "bundled_jetbrains_mono",
            displayName = "JetBrains Mono",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.jetbrains_mono,
            supportsVariableWidth = false,
            supportsVariableWeight = true,
            category = "Tabular Mono"
        ),
        ClockFontItem(
            id = "bundled_playfair",
            displayName = "Playfair Display",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.playfair_display,
            supportsVariableWidth = false,
            supportsVariableWeight = true,
            category = "Editorial Serif"
        ),
        ClockFontItem(
            id = "bundled_jakarta",
            displayName = "Plus Jakarta",
            sourceType = FontSourceType.BUNDLED,
            resId = R.font.plus_jakarta_sans,
            supportsVariableWidth = false,
            supportsVariableWeight = true,
            category = "Modern Sans"
        )
    )

    suspend fun scanSystemAndDeviceFonts(): List<ClockFontItem> = withContext(Dispatchers.IO) {
        val candidateDirs = listOf(
            File("/system/fonts"),
            File("/system/font"),
            File("/data/fonts/files")
        )
        val collected = mutableListOf<ClockFontItem>()
        val seenNames = mutableSetOf<String>()

        for (dir in candidateDirs) {
            if (!dir.exists() || !dir.isDirectory || !dir.canRead()) continue
            val files = dir.listFiles { file ->
                file.isFile && (file.name.endsWith(".ttf", ignoreCase = true) ||
                    file.name.endsWith(".otf", ignoreCase = true))
            } ?: continue

            for (file in files.sortedBy { it.name.lowercase() }) {
                val lower = file.name.lowercase()
                if (lower.contains("emoji") || lower.contains("notosans") && !lower.contains("roboto") ||
                    lower.contains("symbol") || lower.contains("fallback")
                ) {
                    continue
                }
                val isPreferred = lower.contains("samsung") ||
                    lower.contains("clock") ||
                    lower.contains("sec") ||
                    lower.contains("roboto") ||
                    lower.contains("oneui")
                if (!isPreferred) continue

                val cleanName = file.nameWithoutExtension
                    .replace("-", " ")
                    .replace("_", " ")
                    .trim()
                if (!seenNames.add(cleanName.lowercase())) continue

                val axes = inspectVariableAxes(file)
                collected += ClockFontItem(
                    id = "system_${file.name.lowercase().replace(Regex("[^a-z0-9]"), "_")}",
                    displayName = cleanName,
                    sourceType = FontSourceType.SYSTEM_OR_APP,
                    filePath = file.absolutePath,
                    supportsVariableWidth = axes.hasWidthAxis,
                    supportsVariableWeight = axes.hasWeightAxis,
                    category = if (lower.contains("samsung") || lower.contains("sec")) "Samsung System" else "Device"
                )
                if (collected.size >= 16) break
            }
        }
        collected
    }

    suspend fun scanInstalledFontPackages(): List<ClockFontItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val installed = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
            }
        }.getOrDefault(emptyList())

        val collected = mutableListOf<ClockFontItem>()
        val seenIds = mutableSetOf<String>()

        for (appInfo in installed) {
            if (appInfo.packageName == context.packageName) continue
            val apkPath = appInfo.publicSourceDir ?: appInfo.sourceDir ?: continue
            val apkFile = File(apkPath)
            if (!apkFile.exists() || !apkFile.canRead()) continue

            val pkgLower = appInfo.packageName.lowercase()
            val label = runCatching { pm.getApplicationLabel(appInfo)?.toString()?.trim() }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: appInfo.packageName
            val labelLower = label.lowercase()

            val isKnownFontPackage = pkgLower.contains("monotype") ||
                pkgLower.contains("flipfont") ||
                pkgLower.contains("zfont") ||
                pkgLower.contains("font") ||
                pkgLower.contains("lockscreen") ||
                labelLower.contains("lockscreen") ||
                labelLower.contains("font")

            val isUserAppSmall = ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0) &&
                ((appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0) &&
                apkFile.length() in 4_096L..6_000_000L

            if (!isKnownFontPackage && !isUserAppSmall) continue

            val extracted = extractFontsFromApk(
                apkFile = apkFile,
                packageName = appInfo.packageName,
                appLabel = label
            )
            for (item in extracted) {
                if (seenIds.add(item.id)) {
                    collected += item
                }
            }
            if (collected.size >= 40) break
        }
        collected.sortedBy { it.displayName.lowercase() }
    }

    internal fun extractFontsFromApk(
        apkFile: File,
        packageName: String,
        appLabel: String
    ): List<ClockFontItem> {
        val results = mutableListOf<ClockFontItem>()
        runCatching {
            ZipFile(apkFile).use { zip ->
                val fontEntries = zip.entries().asSequence()
                    .filter { entry ->
                        if (entry.isDirectory || entry.size <= 1024L || entry.size > 15_000_000L) return@filter false
                        val nameLower = entry.name.lowercase()
                        val inFontFolder = nameLower.startsWith("assets/fonts/") ||
                            nameLower.startsWith("assets/") ||
                            nameLower.startsWith("res/font/")
                        val hasFontExt = nameLower.endsWith(".ttf") ||
                            nameLower.endsWith(".otf") ||
                            nameLower.endsWith(".ttc")
                        val skipNoise = nameLower.contains("emoji") ||
                            nameLower.contains("materialicons") ||
                            nameLower.contains("fontawesome") ||
                            nameLower.contains("fallback")
                        inFontFolder && hasFontExt && !skipNoise
                    }
                    .take(4)
                    .toList()

                val multiEntry = fontEntries.size > 1
                val safePkg = packageName.replace(Regex("[^A-Za-z0-9_]"), "_")
                for (entry in fontEntries) {
                    val fileName = entry.name.substringAfterLast('/')
                    val ext = fileName.substringAfterLast('.', "ttf").lowercase()
                    val entryBase = fileName.substringBeforeLast('.')
                        .replace(Regex("[^A-Za-z0-9 _-]"), "")
                        .trim()
                    val safeEntry = entryBase.replace(Regex("[^A-Za-z0-9_]"), "_").ifEmpty { "font" }
                    val cachedFile = File(packageFontsDir, "${safePkg}_${safeEntry}.$ext")

                    if (!cachedFile.exists() || cachedFile.length() != entry.size) {
                        zip.getInputStream(entry).use { input ->
                            FileOutputStream(cachedFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }

                    if (!isValidFontHeader(cachedFile)) {
                        cachedFile.delete()
                        continue
                    }

                    val axes = inspectVariableAxes(cachedFile)
                    val displayTitle = if (multiEntry && entryBase.isNotBlank()) {
                        "${appLabel.take(20)} • ${entryBase.take(14)}"
                    } else {
                        appLabel.ifBlank { entryBase }.take(30)
                    }

                    results += ClockFontItem(
                        id = "pkg_${safePkg}_$safeEntry",
                        displayName = displayTitle,
                        sourceType = FontSourceType.FONT_PACKAGE,
                        filePath = cachedFile.absolutePath,
                        supportsVariableWidth = axes.hasWidthAxis,
                        supportsVariableWeight = axes.hasWeightAxis,
                        category = "Font APK"
                    )
                }
            }
        }
        return results
    }

    suspend fun importFontFromUri(uri: Uri): Result<ClockFontItem> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(uri) ?: "CustomFont_${System.currentTimeMillis()}.ttf"
            val ext = when {
                rawName.endsWith(".otf", ignoreCase = true) -> "otf"
                rawName.endsWith(".ttc", ignoreCase = true) -> "ttc"
                else -> "ttf"
            }

            val tempFile = File(context.cacheDir, "temp_import_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected font file")

            if (!isValidFontHeader(tempFile)) {
                tempFile.delete()
                error("Selected file is not a valid TTF or OTF font")
            }

            val testTypeface = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
            if (testTypeface == null) {
                tempFile.delete()
                error("Android could not parse this font file")
            }

            val safeBase = rawName.substringBeforeLast(".")
                .replace(Regex("[^A-Za-z0-9 _-]"), "")
                .trim()
                .ifEmpty { "Custom Font" }

            val uniqueId = "imported_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(customFontsDir, "$uniqueId.$ext")
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()

            val axes = inspectVariableAxes(destFile)
            val item = ClockFontItem(
                id = uniqueId,
                displayName = safeBase.take(28),
                sourceType = FontSourceType.IMPORTED_FILE,
                filePath = destFile.absolutePath,
                supportsVariableWidth = axes.hasWidthAxis,
                supportsVariableWeight = axes.hasWeightAxis,
                category = ext.uppercase()
            )
            typefaceCache[item.id] = testTypeface
            item
        }
    }

    fun deleteImportedFont(item: ClockFontItem) {
        if (item.sourceType != FontSourceType.IMPORTED_FILE) return
        item.filePath?.let { path ->
            runCatching { File(path).delete() }
        }
        typefaceCache.remove(item.id)
    }

    fun resolveBaseTypeface(fontItem: ClockFontItem?): Typeface {
        if (fontItem == null) return Typeface.DEFAULT_BOLD
        typefaceCache[fontItem.id]?.let { return it }

        val loaded = when {
            fontItem.resId != null -> {
                runCatching { ResourcesCompat.getFont(context, fontItem.resId) }.getOrNull()
            }
            fontItem.filePath != null -> {
                val f = File(fontItem.filePath)
                if (f.exists() && f.canRead()) {
                    runCatching { Typeface.createFromFile(f) }.getOrNull()
                } else null
            }
            else -> null
        } ?: Typeface.DEFAULT_BOLD

        typefaceCache[fontItem.id] = loaded
        return loaded
    }

    fun resolveStyledTypeface(
        fontItem: ClockFontItem?,
        weight: Int,
        widthPercent: Float,
        isItalic: Boolean
    ): Typeface {
        val base = resolveBaseTypeface(fontItem)
        val clampedWeight = weight.coerceIn(100, 900)
        val clampedWidth = widthPercent.coerceIn(50f, 180f)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && fontItem?.filePath != null) {
            val variation = "'wght' $clampedWeight, 'wdth' $clampedWidth"
            val file = File(fontItem.filePath)
            if (file.exists() && file.canRead()) {
                val built = runCatching {
                    Typeface.Builder(file)
                        .setFontVariationSettings(variation)
                        .setWeight(clampedWeight)
                        .setItalic(isItalic)
                        .build()
                }.getOrNull()
                if (built != null) return built
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Typeface.create(base, clampedWeight, isItalic)
        }

        val style = when {
            clampedWeight >= 600 && isItalic -> Typeface.BOLD_ITALIC
            clampedWeight >= 600 -> Typeface.BOLD
            isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }

    private fun isValidFontHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 12) return false
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(4)
                raf.readFully(header)
                val isTtf = header[0] == 0x00.toByte() && header[1] == 0x01.toByte() &&
                    header[2] == 0x00.toByte() && header[3] == 0x00.toByte()
                val tag = String(header, Charsets.US_ASCII)
                isTtf || tag == "OTTO" || tag == "true" || tag == "typ1" || tag == "ttcf"
            }
        }.getOrDefault(false)
    }

    private data class FontAxesInfo(
        val hasWidthAxis: Boolean = false,
        val hasWeightAxis: Boolean = false
    )

    private fun inspectVariableAxes(file: File): FontAxesInfo {
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                if (raf.length() < 12) return FontAxesInfo()
                val offsetTable = ByteArray(12)
                raf.readFully(offsetTable)
                val buf = ByteBuffer.wrap(offsetTable).order(ByteOrder.BIG_ENDIAN)
                val sfntVersion = buf.int
                val numTables = buf.short.toInt() and 0xFFFF
                if (sfntVersion == 0x74746366) return FontAxesInfo() // TTC

                var fvarOffset = -1L
                var fvarLength = 0
                val record = ByteArray(16)
                for (i in 0 until minOf(numTables, 64)) {
                    raf.readFully(record)
                    val tag = String(record, 0, 4, Charsets.US_ASCII)
                    if (tag == "fvar") {
                        val recBuf = ByteBuffer.wrap(record).order(ByteOrder.BIG_ENDIAN)
                        recBuf.int // tag
                        recBuf.int // checksum
                        fvarOffset = recBuf.int.toLong() and 0xFFFFFFFFL
                        fvarLength = recBuf.int
                        break
                    }
                }
                if (fvarOffset <= 0L || fvarLength < 16) return FontAxesInfo()

                raf.seek(fvarOffset)
                val fvarBytes = ByteArray(minOf(fvarLength, 2048))
                raf.readFully(fvarBytes)
                val fvarBuf = ByteBuffer.wrap(fvarBytes).order(ByteOrder.BIG_ENDIAN)
                fvarBuf.int // major/minor version
                val axesOffset = fvarBuf.short.toInt() and 0xFFFF
                fvarBuf.short // reserved
                val axisCount = fvarBuf.short.toInt() and 0xFFFF
                val axisSize = fvarBuf.short.toInt() and 0xFFFF

                var hasWidth = false
                var hasWeight = false
                for (a in 0 until minOf(axisCount, 16)) {
                    val pos = axesOffset + a * axisSize
                    if (pos + 4 <= fvarBytes.size) {
                        val axisTag = String(fvarBytes, pos, 4, Charsets.US_ASCII)
                        if (axisTag == "wdth") hasWidth = true
                        if (axisTag == "wght") hasWeight = true
                    }
                }
                FontAxesInfo(hasWidthAxis = hasWidth, hasWeightAxis = hasWeight)
            }
        }.getOrDefault(FontAxesInfo())
    }
}
