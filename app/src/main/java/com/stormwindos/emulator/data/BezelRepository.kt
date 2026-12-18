package com.stormwindos.emulator.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import com.stormwindos.emulator.ui.emulator.bezel.NormalizedRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class BezelManifestDto(
    val version: Int = 1,
    val bezels: List<BezelManifestItemDto> = emptyList(),
    val onlineCatalog: List<OnlineBezelItemDto> = emptyList(),
)

@Serializable
data class BezelManifestItemDto(
    val id: String,
    val name: String,
    val source: String = "STORM",
    val category: String = "ALL",
    val systems: List<String> = listOf("ALL"),
    val assetFile: String = "",
    val portraitAssetFile: String = "",
    val width: Int = 1280,
    val height: Int = 720,
    val cutoutLeft: Float = 0.125f,
    val cutoutTop: Float = 0.0f,
    val cutoutRight: Float = 0.875f,
    val cutoutBottom: Float = 1.0f,
    val portraitCutoutLeft: Float? = null,
    val portraitCutoutTop: Float? = null,
    val portraitCutoutRight: Float? = null,
    val portraitCutoutBottom: Float? = null,
)

@Serializable
data class OnlineBezelItemDto(
    val id: String,
    val name: String,
    val source: String = "",
    val systems: List<String> = listOf("ALL"),
    val url: String = "",
    val portrait: Boolean = false,
)

data class BezelEntry(
    val id: String,
    val name: String,
    val source: String,
    val category: String,
    val systems: List<String>,
    val assetPath: String?,
    val portraitAssetPath: String?,
    val filePath: String?,
    val portraitFilePath: String?,
    val width: Int,
    val height: Int,
    val cutout: NormalizedRect,
    val portraitCutout: NormalizedRect? = null,
    val isCustom: Boolean = false,
    val isOnlineDownloaded: Boolean = false,
) {
    val hasPortraitAsset: Boolean
        get() = !portraitAssetPath.isNullOrBlank() || !portraitFilePath.isNullOrBlank()

    fun matchesSystem(system: ConsoleSystem): Boolean =
        systems.any { it.equals("ALL", ignoreCase = true) || it.equals(system.name, ignoreCase = true) }
}

@Serializable
private data class DownloadedBezelMeta(
    val id: String,
    val name: String,
    val source: String,
    val systems: List<String>,
    val fileName: String,
    val width: Int,
    val height: Int,
    val cutoutLeft: Float,
    val cutoutTop: Float,
    val cutoutRight: Float,
    val cutoutBottom: Float,
    val portrait: Boolean = false,
)

data class LoadedBezelGraphics(
    val entry: BezelEntry,
    val landscapeBitmap: Bitmap?,
    val portraitBitmap: Bitmap?,
    val leftPillarColorArgb: Int,
    val rightPillarColorArgb: Int,
)

object BezelRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    @Volatile private var cachedManifest: BezelManifestDto? = null

    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }
    private val pillarColorCache = HashMap<String, Pair<Int, Int>>()

    fun bezelsRootDir(context: Context): File = File(context.filesDir, "bezels").apply { mkdirs() }
    fun customBezelsDir(context: Context): File = File(bezelsRootDir(context), "custom").apply { mkdirs() }
    fun onlineBezelsDir(context: Context): File = File(bezelsRootDir(context), "online").apply { mkdirs() }

    private fun loadManifest(context: Context): BezelManifestDto {
        cachedManifest?.let { return it }
        val parsed = runCatching {
            context.assets.open("bezels/bezel_manifest.json").bufferedReader(Charsets.UTF_8).use {
                json.decodeFromString<BezelManifestDto>(it.readText())
            }
        }.getOrDefault(BezelManifestDto())
        cachedManifest = parsed
        return parsed
    }

    fun listOnlineCatalog(context: Context, system: ConsoleSystem? = null): List<OnlineBezelItemDto> {
        val all = loadManifest(context).onlineCatalog
        if (system == null) return all
        return all.filter { item ->
            item.systems.any { it.equals("ALL", ignoreCase = true) || it.equals(system.name, ignoreCase = true) }
        }
    }

    fun listBezelsForSystem(context: Context, system: ConsoleSystem? = null): List<BezelEntry> {
        val result = ArrayList<BezelEntry>()

        // 1. Custom / downloaded bezels (most recently added or sorted cleanly)
        listMetaDir(customBezelsDir(context), isCustom = true, isOnline = false, out = result)
        listMetaDir(onlineBezelsDir(context), isCustom = false, isOnline = true, out = result)

        // 2. Built-in manifest bezels
        for (item in loadManifest(context).bezels) {
            result.add(
                BezelEntry(
                    id = item.id,
                    name = item.name,
                    source = item.source,
                    category = item.category,
                    systems = item.systems,
                    assetPath = item.assetFile.takeIf { it.isNotBlank() }?.let { "bezels/$it" },
                    portraitAssetPath = item.portraitAssetFile.takeIf { it.isNotBlank() }?.let { "bezels/$it" },
                    filePath = null,
                    portraitFilePath = null,
                    width = item.width,
                    height = item.height,
                    cutout = NormalizedRect(item.cutoutLeft, item.cutoutTop, item.cutoutRight, item.cutoutBottom),
                    portraitCutout = if (
                        item.portraitCutoutLeft != null &&
                        item.portraitCutoutTop != null &&
                        item.portraitCutoutRight != null &&
                        item.portraitCutoutBottom != null
                    ) {
                        NormalizedRect(
                            item.portraitCutoutLeft,
                            item.portraitCutoutTop,
                            item.portraitCutoutRight,
                            item.portraitCutoutBottom,
                        )
                    } else {
                        null
                    },
                )
            )
        }

        if (system == null) return result
        val exact = result.filter { e -> e.systems.any { it.equals(system.name, ignoreCase = true) } }
        val universal = result.filter { e -> e.systems.any { it.equals("ALL", ignoreCase = true) } && e !in exact }
        return exact + universal
    }

    private fun listMetaDir(dir: File, isCustom: Boolean, isOnline: Boolean, out: MutableList<BezelEntry>) {
        val files = dir.listFiles()?.sortedBy { it.name.lowercase() } ?: return
        for (f in files) {
            if (f.isFile && f.name.endsWith(".json", ignoreCase = true)) {
                val meta = runCatching { json.decodeFromString<DownloadedBezelMeta>(f.readText()) }.getOrNull() ?: continue
                val img = File(dir, meta.fileName)
                if (!img.isFile) continue
                val cut = NormalizedRect(meta.cutoutLeft, meta.cutoutTop, meta.cutoutRight, meta.cutoutBottom)
                out.add(
                    BezelEntry(
                        id = meta.id,
                        name = meta.name,
                        source = meta.source,
                        category = if (isCustom) "Custom" else "Online",
                        systems = meta.systems,
                        assetPath = null,
                        portraitAssetPath = null,
                        filePath = if (meta.portrait) null else img.absolutePath,
                        portraitFilePath = if (meta.portrait) img.absolutePath else null,
                        width = meta.width,
                        height = meta.height,
                        cutout = cut,
                        portraitCutout = if (meta.portrait) cut else null,
                        isCustom = isCustom,
                        isOnlineDownloaded = isOnline,
                    )
                )
            }
        }
    }

    fun findById(context: Context, id: String?): BezelEntry? {
        if (id.isNullOrBlank()) return null
        return listBezelsForSystem(context, null).firstOrNull { it.id == id }
    }

    suspend fun loadBezelGraphics(context: Context, bezelId: String?): LoadedBezelGraphics? = withContext(Dispatchers.IO) {
        if (bezelId.isNullOrBlank()) return@withContext null
        val entry = findById(context, bezelId) ?: return@withContext null
        val landBmp = loadBitmap(context, entry.assetPath, entry.filePath, maxDim = 1600)
        val portBmp = loadBitmap(context, entry.portraitAssetPath, entry.portraitFilePath, maxDim = 1600)
        val refBmp = landBmp ?: portBmp ?: return@withContext null
        val colors = pillarColorCache.getOrPut(entry.id) {
            val w = refBmp.width
            val h = refBmp.height
            val px = IntArray(w * h)
            refBmp.getPixels(px, 0, w, 0, 0, w, h)
            BezelLayoutMath.sampleEdgePillarColors(px, w, h)
        }
        LoadedBezelGraphics(
            entry = entry,
            landscapeBitmap = landBmp,
            portraitBitmap = portBmp,
            leftPillarColorArgb = colors.first,
            rightPillarColorArgb = colors.second,
        )
    }

    fun loadThumbnail(context: Context, entry: BezelEntry): Bitmap? =
        loadBitmap(context, entry.assetPath ?: entry.portraitAssetPath, entry.filePath ?: entry.portraitFilePath, maxDim = 320)

    private fun loadBitmap(context: Context, assetPath: String?, filePath: String?, maxDim: Int): Bitmap? {
        val key = "${assetPath.orEmpty()}|${filePath.orEmpty()}|$maxDim"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            when {
                !filePath.isNullOrBlank() && File(filePath).isFile -> BitmapFactory.decodeFile(filePath, boundsOpts)
                !assetPath.isNullOrBlank() -> context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                else -> return null
            }
        }
        val origW = boundsOpts.outWidth.coerceAtLeast(1)
        val origH = boundsOpts.outHeight.coerceAtLeast(1)
        var sample = 1
        while (origW / sample > maxDim || origH / sample > maxDim) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = runCatching {
            when {
                !filePath.isNullOrBlank() && File(filePath).isFile -> BitmapFactory.decodeFile(filePath, decodeOpts)
                !assetPath.isNullOrBlank() -> context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                else -> null
            }
        }.getOrNull() ?: return null
        bitmapCache.put(key, bmp)
        return bmp
    }

    suspend fun downloadOnlineBezel(context: Context, item: OnlineBezelItemDto): BezelEntry? = withContext(Dispatchers.IO) {
        val dir = onlineBezelsDir(context)
        val outFile = File(dir, "${item.id}.png")
        val metaFile = File(dir, "${item.id}.json")
        runCatching {
            val conn = (URL(item.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 25000
                setRequestProperty("User-Agent", "STORM-WINDOS/1.10.0")
            }
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            val bmp = BitmapFactory.decodeFile(outFile.absolutePath) ?: return@runCatching null
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val cut = BezelLayoutMath.detectCutoutFromAlpha(pixels, bmp.width, bmp.height)
            val w = bmp.width
            val h = bmp.height
            bmp.recycle()

            val meta = DownloadedBezelMeta(
                id = item.id,
                name = item.name,
                source = item.source,
                systems = item.systems,
                fileName = outFile.name,
                width = w,
                height = h,
                cutoutLeft = cut.left,
                cutoutTop = cut.top,
                cutoutRight = cut.right,
                cutoutBottom = cut.bottom,
                portrait = item.portrait || h > w,
            )
            metaFile.writeText(json.encodeToString(meta))
            findById(context, item.id)
        }.getOrNull()
    }

    suspend fun importCustomBezel(
        context: Context,
        uri: Uri,
        displayName: String?,
        system: ConsoleSystem,
    ): BezelEntry? = withContext(Dispatchers.IO) {
        val rawName = (displayName ?: "custom_bezel_${System.currentTimeMillis()}.png")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (rawName.endsWith(".cfg", ignoreCase = true)) {
            // Optional RetroArch overlay .cfg pointing to PNG inside same directory (save descriptor if plain)
            return@withContext null
        }
        val ext = if (rawName.endsWith(".webp", ignoreCase = true)) "webp" else "png"
        val baseId = "custom_${rawName.substringBeforeLast('.')}_${System.currentTimeMillis() % 100000}"
        val dir = customBezelsDir(context)
        val dst = File(dir, "$baseId.$ext")
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dst).use { output -> input.copyTo(output) }
            }
            val bmp = BitmapFactory.decodeFile(dst.absolutePath) ?: return@runCatching null
            val px = IntArray(bmp.width * bmp.height)
            bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val cut = BezelLayoutMath.detectCutoutFromAlpha(px, bmp.width, bmp.height)
            val w = bmp.width
            val h = bmp.height
            bmp.recycle()

            val meta = DownloadedBezelMeta(
                id = baseId,
                name = rawName.substringBeforeLast('.'),
                source = "Imported",
                systems = listOf(system.name),
                fileName = dst.name,
                width = w,
                height = h,
                cutoutLeft = cut.left,
                cutoutTop = cut.top,
                cutoutRight = cut.right,
                cutoutBottom = cut.bottom,
                portrait = h > w,
            )
            File(dir, "$baseId.json").writeText(json.encodeToString(meta))
            findById(context, baseId)
        }.getOrNull()
    }
}
