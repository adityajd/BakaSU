package org.bakasu.bakasu.ui.screen.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ArrowBack
import androidx.compose.material.icons.twotone.Close
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.bakasu.bakasu.data.AppSettingsRepository
import org.bakasu.bakasu.ui.theme.CardConfig
import org.bakasu.bakasu.ui.theme.ThemeConfig
import org.json.JSONArray
import org.json.JSONObject
import org.koin.compose.koinInject

private const val THEME_PREFS = "home_theme"
private const val MAX_PACKAGE_BYTES = 128L * 1024L * 1024L
private const val MAX_ENTRY_BYTES = 64L * 1024L * 1024L
private const val MAX_TOTAL_IMAGE_BYTES = 256L * 1024L * 1024L
private const val TAG_BITS = 128
private const val SEALED_MEDIA_HEADER = 24

private val MEDIA_KEY = hexKey("13c4b9e823e7bce77af4b5e7add9af20f773cf51c25e968a8ab830f905113b31")
private val PACKAGE_KEY = hexKey("41dc174e5096b4ee93311cc892b132e21961012b14cf2179540f203ca72ab9c1")
private val previewCache = HashMap<String, ImageBitmap?>()

private fun hexKey(hex: String): SecretKeySpec = SecretKeySpec(
    ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() },
    "AES",
)

private data class StoreTheme(
    val id: String,
    val version: Int,
    val name: String,
    val author: String,
    val description: String,
    val tags: List<String>,
    val adaptive: Boolean,
    val dynamic: Boolean,
    val r18: Boolean,
    val size: Long,
    val sha256: String,
    val path: String,
    val previewPath: String,
    val screenshotPaths: List<String>,
    val downloads: Long,
    val heat: Long,
    val updatedAt: String,
)

private data class ParsedTheme(
    val background: ByteArray?,
    val header: ByteArray?,
    val avatar: ByteArray?,
    val keyColor: Int?,
    val cardAlpha: Float?,
)

private object ThemeStoreNet {
    val SOURCES = listOf(
        "https://themes.neko.shirkneko.top:8443/" to "Kaorios Mirror (8443)",
        "https://theme.shirkneko.top/" to "Kaorios Primary",
    )

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val tokens = HashMap<String, Pair<String, Long>>()

    fun accessToken(base: String): String {
        val now = System.currentTimeMillis() / 1000L
        synchronized(tokens) {
            tokens[base]?.let { (token, expires) -> if (expires > now + 60L) return token }
        }
        val endpoint = base.trimEnd('/') + "/client/access"
        val body = "{\"name\":\"SukiSU Android\"}".toRequestBody("application/json".toMediaType())
        val acquired = runCatching {
            client.newCall(
                Request.Builder()
                    .url(endpoint)
                    .header("X-Requested-With", "SukiSUThemeAdmin")
                    .header("Cache-Control", "no-store")
                    .post(body)
                    .build(),
            ).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val payload = JSONObject(response.body?.string().orEmpty())
                val token = payload.optString("accessToken", "")
                token.takeIf { it.isNotBlank() }?.let { it to payload.optLong("expiresAt", 0L) }
            }
        }.getOrNull()
        if (acquired != null) synchronized(tokens) { tokens[base] = acquired }
        return acquired?.first.orEmpty()
    }

    fun authed(url: String, base: String): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("X-Requested-With", "SukiSUThemeAdmin")
        accessToken(base).takeIf { it.isNotEmpty() }?.let {
            builder.header("X-Sukisu-Theme-Token", it)
        }
        return builder
    }

    fun url(base: String, path: String): String? {
        val clean = path.trim().trimStart('/')
        if (clean.isEmpty() || clean.contains("..") ||
            clean.startsWith("http://") || clean.startsWith("https://")
        ) {
            return null
        }
        return base.trimEnd('/') + "/" + clean
    }

    fun loadCatalog(base: String): List<StoreTheme> {
        val url = url(base, "catalog.json") ?: error("Invalid theme store URL")
        val text = client.newCall(authed(url, base).build()).execute().use { response ->
            if (!response.isSuccessful) error("Catalog HTTP ${response.code}")
            response.body?.string() ?: error("Empty catalog")
        }
        val root = JSONObject(text)
        if (root.optBoolean("maintenance", false)) error("Theme store is in maintenance")
        val array = root.optJSONArray("themes") ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val path = o.optString("path", "")
            if (path.isBlank() || path.contains("..")) return@mapNotNull null
            val tagsJson = o.optJSONArray("tags")
            val tags = if (tagsJson != null) {
                (0 until tagsJson.length()).map { tagsJson.optString(it) }
            } else {
                emptyList()
            }
            val shotsJson = o.optJSONArray("screenshotPaths")
            val screenshots = if (shotsJson != null) {
                (0 until shotsJson.length())
                    .map { shotsJson.optString(it) }
                    .filter { it.isNotBlank() && !it.contains("..") }
            } else {
                emptyList()
            }
            StoreTheme(
                id = o.optString("id", ""),
                version = o.optInt("version", 1),
                name = o.optString("name", "Untitled"),
                author = o.optString("author", "Unknown"),
                description = o.optString("description", ""),
                tags = tags,
                adaptive = o.optBoolean("adaptive", false),
                dynamic = o.optBoolean("dynamic", false),
                r18 = o.optBoolean("r18", false),
                size = o.optLong("size", 0L),
                sha256 = o.optString("sha256", ""),
                path = path,
                previewPath = o.optString("previewPath", ""),
                screenshotPaths = screenshots,
                downloads = o.optLong("downloads", 0L),
                heat = o.optLong("heat", o.optLong("downloads", 0L)),
                updatedAt = o.optString("updatedAt", ""),
            )
        }
    }

    fun fetchImage(url: String, base: String): ImageBitmap? {
        val bytes = client.newCall(authed(url, base).build()).execute().use { response ->
            if (!response.isSuccessful) return null
            val raw = response.body?.bytes() ?: return null
            if (raw.size > MAX_ENTRY_BYTES) return null
            openSealedMedia(raw) ?: return null
        }
        return decodeImage(bytes)
    }

    fun downloadTo(file: File, base: String, theme: StoreTheme, onProgress: (Float) -> Unit) {
        val url = url(base, theme.path) ?: error("Invalid package path")
        client.newCall(authed(url, base).build()).execute().use { response ->
            if (!response.isSuccessful) error("Download HTTP ${response.code}")
            val body = response.body ?: error("Empty download")
            val expected = body.contentLength().takeIf { it > 0 } ?: theme.size
            if (expected > MAX_PACKAGE_BYTES) error("Theme package too large")
            body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var written = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        written += count
                        if (written > MAX_PACKAGE_BYTES) error("Theme package too large")
                        output.write(buffer, 0, count)
                        if (expected > 0) onProgress((written.toFloat() / expected).coerceIn(0f, 1f))
                    }
                    if (theme.size > 0 && written != theme.size) error("Package size mismatch")
                }
            }
        }
        if (theme.sha256.isNotBlank()) {
            val digest = MessageDigest.getInstance("SHA-256")
            val hex = file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
            if (!hex.equals(theme.sha256, ignoreCase = true)) {
                file.delete()
                error("Package checksum mismatch")
            }
        }
    }
}

private object ThemeCache {
    private const val MAX_CACHED_PACKAGES = 30
    private const val MAX_CACHE_BYTES = 256L * 1024L * 1024L

    private fun dir(context: Context): File {
        val folder = File(context.filesDir, "theme_store/downloads")
        folder.mkdirs()
        return folder
    }

    private fun indexFile(context: Context): File = File(context.filesDir, "theme_store/downloads.json")

    private fun safeId(id: String): String {
        val filtered = id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64)
        return filtered.ifBlank { "theme" }
    }

    fun packageFile(context: Context, id: String, version: Int): File = File(dir(context), "${safeId(id)}-v$version.sukisu")

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun isVerified(file: File, theme: StoreTheme): Boolean {
        if (!file.isFile) return false
        if (theme.size > 0 && file.length() != theme.size) return false
        if (theme.sha256.isNotBlank() && !sha256Of(file).equals(theme.sha256, ignoreCase = true)) {
            return false
        }
        return true
    }

    fun record(context: Context, theme: StoreTheme) {
        val items = loadEntries(context).toMutableList()
        items.removeAll { it.optString("id") == theme.id && it.optInt("version") == theme.version }
        val entry = JSONObject()
        entry.put("id", theme.id)
        entry.put("version", theme.version)
        entry.put("name", theme.name)
        entry.put("author", theme.author)
        entry.put("description", theme.description)
        entry.put("tags", JSONArray(theme.tags))
        entry.put("adaptive", theme.adaptive)
        entry.put("dynamic", theme.dynamic)
        entry.put("r18", theme.r18)
        entry.put("size", theme.size)
        entry.put("sha256", theme.sha256)
        entry.put("path", theme.path)
        entry.put("previewPath", theme.previewPath)
        entry.put("screenshotPaths", JSONArray(theme.screenshotPaths))
        entry.put("downloads", theme.downloads)
        entry.put("updatedAt", theme.updatedAt)
        items.add(0, entry)
        val trimmed = items.take(MAX_CACHED_PACKAGES)
        val file = indexFile(context)
        file.parentFile?.mkdirs()
        file.writeText(JSONArray(trimmed).toString())
        prune(context, trimmed)
    }

    fun loadEntries(context: Context): List<JSONObject> {
        val file = indexFile(context)
        if (!file.isFile) return emptyList()
        return runCatching {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { array.optJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    fun loadThemes(context: Context): List<StoreTheme> {
        return loadEntries(context).mapNotNull { o ->
            val id = o.optString("id", "")
            val version = o.optInt("version", 1)
            if (id.isBlank() || !packageFile(context, id, version).isFile) return@mapNotNull null
            val tagsJson = o.optJSONArray("tags")
            val shotsJson = o.optJSONArray("screenshotPaths")
            StoreTheme(
                id = id,
                version = version,
                name = o.optString("name", "Untitled"),
                author = o.optString("author", "Unknown"),
                description = o.optString("description", ""),
                tags = if (tagsJson != null) (0 until tagsJson.length()).map { tagsJson.optString(it) } else emptyList(),
                adaptive = o.optBoolean("adaptive", false),
                dynamic = o.optBoolean("dynamic", false),
                r18 = o.optBoolean("r18", false),
                size = o.optLong("size", 0L),
                sha256 = o.optString("sha256", ""),
                path = o.optString("path", ""),
                previewPath = o.optString("previewPath", ""),
                screenshotPaths = if (shotsJson != null) (0 until shotsJson.length()).map { shotsJson.optString(it) } else emptyList(),
                downloads = o.optLong("downloads", 0L),
                heat = o.optLong("heat", 0L),
                updatedAt = o.optString("updatedAt", ""),
            )
        }
    }

    private fun prune(context: Context, keep: List<JSONObject>) {
        val keepNames = keep.map { packageFile(context, it.optString("id"), it.optInt("version")).name }.toSet()
        val files = dir(context).listFiles() ?: return
        var total = files.sumOf { it.length() }
        files.forEach { file ->
            if (file.name !in keepNames || total > MAX_CACHE_BYTES) {
                total -= file.length()
                file.delete()
            }
        }
    }

    fun getOrDownload(
        context: Context,
        base: String,
        theme: StoreTheme,
        onProgress: (Float) -> Unit,
    ): File {
        val finalFile = packageFile(context, theme.id, theme.version)
        if (isVerified(finalFile, theme)) {
            onProgress(1f)
            return finalFile
        }
        val part = File(dir(context), "${finalFile.name}.part")
        ThemeStoreNet.downloadTo(part, base, theme, onProgress)
        if (!isVerified(part, theme)) {
            part.delete()
            error("Package checksum mismatch")
        }
        if (finalFile.exists() && !finalFile.delete()) error("Cannot replace cached package")
        if (!part.renameTo(finalFile)) {
            part.copyTo(finalFile, overwrite = true)
            part.delete()
        }
        record(context, theme)
        return finalFile
    }
}

private fun openSealedMedia(raw: ByteArray): ByteArray? {
    if (raw.size < SEALED_MEDIA_HEADER) return raw
    if (raw[0] != 'S'.code.toByte() || raw[1] != 'K'.code.toByte() ||
        raw[2] != 'M'.code.toByte() || raw[3] != '1'.code.toByte()
    ) {
        return raw
    }
    val iv = raw.copyOfRange(4, 16)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, MEDIA_KEY, GCMParameterSpec(TAG_BITS, iv))
    return runCatching { cipher.doFinal(raw, SEALED_MEDIA_HEADER, raw.size - SEALED_MEDIA_HEADER) }.getOrNull()
}

private fun decodeImage(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val target = 720
    val ratio = maxOf(1, (maxOf(bounds.outWidth, bounds.outHeight) + target - 1) / target)
    val options = BitmapFactory.Options().apply { inSampleSize = ratio }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}

private fun readLimited(input: InputStream, maxBytes: Long): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(32 * 1024)
    var total = 0L
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        if (total > maxBytes) error("Theme entry too large")
        out.write(buffer, 0, count)
    }
    return out.toByteArray()
}

private fun isThemeImage(name: String): Boolean = when (name) {
    "background", "card_background", "dynamic_wallpaper", "dynamic_home_card",
    "background_light", "background_dark", "card_background_light", "card_background_dark",
    "header", "avatar",
    -> true

    else -> false
}

private fun parseThemePackage(file: File, darkMode: Boolean): ParsedTheme {
    val raw = file.readBytes()
    if (raw.size < 16 || raw[0] != 'S'.code.toByte() || raw[1] != 'K'.code.toByte() ||
        raw[2] != 'T'.code.toByte() || raw[3] != 'H'.code.toByte()
    ) {
        error("Unsupported theme package header")
    }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, PACKAGE_KEY, GCMParameterSpec(TAG_BITS, raw.copyOfRange(4, 16)))
    val plain = cipher.doFinal(raw, 16, raw.size - 16)

    var meta: JSONObject? = null
    var background: ByteArray? = null
    var header: ByteArray? = null
    var avatar: ByteArray? = null
    var lightBg: ByteArray? = null
    var darkBg: ByteArray? = null
    var cardBg: ByteArray? = null
    var cardLight: ByteArray? = null
    var cardDark: ByteArray? = null
    var dynamicHomeCard: ByteArray? = null
    var totalImages = 0L

    ZipInputStream(ByteArrayInputStream(plain)).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name == "theme.json") {
                meta = JSONObject(readLimited(zip, 64 * 1024).toString(Charsets.UTF_8))
            } else if (isThemeImage(entry.name)) {
                val bytes = readLimited(zip, MAX_ENTRY_BYTES)
                totalImages += bytes.size
                if (totalImages > MAX_TOTAL_IMAGE_BYTES) error("Theme images too large")
                when (entry.name) {
                    "background", "dynamic_wallpaper" -> background = background ?: bytes
                    "card_background" -> cardBg = cardBg ?: bytes
                    "dynamic_home_card" -> dynamicHomeCard = bytes
                    "background_light" -> lightBg = bytes
                    "background_dark" -> darkBg = bytes
                    "card_background_light" -> cardLight = bytes
                    "card_background_dark" -> cardDark = bytes
                    "header" -> header = bytes
                    "avatar" -> avatar = bytes
                }
            }
            zip.closeEntry()
        }
    }

    val json = meta ?: error("theme.json is missing")
    val variant = if (json.optBoolean("adaptive", false)) {
        json.optJSONObject(if (darkMode) "dark" else "light")
    } else {
        json
    }
    val chosenBg = when {
        json.optBoolean("adaptive", false) && darkMode -> darkBg ?: lightBg
        json.optBoolean("adaptive", false) -> lightBg ?: darkBg
        else -> background
    }
    val keyColor = variant?.optInt("keyColor", -1)?.takeIf { it >= 0 }
        ?: json.optInt("keyColor", -1).takeIf { it >= 0 }
    val alphaPercent = variant?.optInt("cardBackgroundAlphaPercent", -1)?.takeIf { it in 1..100 }
        ?: json.optInt("cardBackgroundAlphaPercent", -1).takeIf { it in 1..100 }
    val finalBg = chosenBg ?: background
    // Header (hero card) uses the theme's card/dynamic-home-card media, never the wallpaper.
    val chosenHeader = when {
        json.optBoolean("adaptive", false) && darkMode ->
            cardDark ?: cardLight ?: dynamicHomeCard ?: cardBg

        json.optBoolean("adaptive", false) ->
            cardLight ?: cardDark ?: dynamicHomeCard ?: cardBg

        else -> header ?: dynamicHomeCard ?: cardBg
    }
    return ParsedTheme(
        background = finalBg,
        header = chosenHeader,
        avatar = avatar,
        keyColor = keyColor,
        cardAlpha = alphaPercent?.let { it / 100f },
    )
}

private fun applyTheme(
    context: Context,
    parsed: ParsedTheme,
    settings: AppSettingsRepository,
    themeConfig: ThemeConfig,
    cardConfig: CardConfig,
    appliedKey: String = "",
) {
    val bgFile = File(context.filesDir, "home_background.png")
    if (parsed.background != null) {
        val bitmap = BitmapFactory.decodeByteArray(parsed.background, 0, parsed.background.size)
            ?: error("Invalid background image")
        bgFile.writeBytes(parsed.background)
        // Also feed BakaSU's built-in custom app background so every screen follows the theme.
        clearBuiltInBackground(context)
        val builtIn = File(context.filesDir, "custom_background_${System.currentTimeMillis()}.jpg")
        builtIn.outputStream().use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                error("Failed to encode app background")
            }
        }
        bitmap.recycle()
        val uri = Uri.fromFile(builtIn)
        settings.background.update { it.copy(uri = uri.toString(), cachedSeedColor = null) }
        themeConfig.customBackgroundUri = uri
        themeConfig.backgroundImageLoaded = false
        cardConfig.updateBackground(true)
        cardConfig.save()
    } else {
        bgFile.delete()
        clearBuiltInBackground(context)
        settings.background.update { it.copy(uri = null, cachedSeedColor = null) }
        themeConfig.customBackgroundUri = null
        themeConfig.backgroundImageLoaded = false
        cardConfig.updateBackground(false)
        cardConfig.save()
    }
    val headerFile = File(context.filesDir, "home_header.png")
    val headerBytes = parsed.header ?: makeGlassHeader(parsed.keyColor)
    if (headerBytes != null) {
        headerFile.writeBytes(headerBytes)
    } else {
        headerFile.delete()
    }
    parsed.avatar?.let { File(context.filesDir, "home_avatar.png").writeBytes(it) }
    context.getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE).edit().apply {
        if (parsed.keyColor != null) putInt("key_color", parsed.keyColor) else remove("key_color")
        if (parsed.cardAlpha != null) putFloat("card_alpha", parsed.cardAlpha) else remove("card_alpha")
        putBoolean("header_glass", parsed.header == null)
        if (appliedKey.isBlank()) remove("applied_key") else putString("applied_key", appliedKey)
        apply()
    }
}

/**
 * Themes without card_background / dynamic_home_card still get a header that
 * follows their palette: a translucent tinted glass PNG that lets the active
 * app background show through, never a copy of the wallpaper.
 */
private fun makeGlassHeader(keyColor: Int?): ByteArray? {
    val width = 720
    val height = 420
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val tint = keyColor ?: 0xFFD7ECF4.toInt()
    val red = android.graphics.Color.red(tint)
    val green = android.graphics.Color.green(tint)
    val blue = android.graphics.Color.blue(tint)
    val colors = intArrayOf(
        android.graphics.Color.argb(120, red, green, blue),
        android.graphics.Color.argb(28, red, green, blue),
    )
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.shader = android.graphics.LinearGradient(
        0f,
        0f,
        width.toFloat(),
        height.toFloat(),
        colors,
        floatArrayOf(0f, 1f),
        android.graphics.Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    val out = java.io.ByteArrayOutputStream()
    return if (bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) out.toByteArray() else null
}

private fun clearBuiltInBackground(context: Context) {
    context.filesDir.listFiles { file ->
        file.name == "custom_background.jpg" || file.name.startsWith("custom_background_")
    }?.forEach { runCatching { it.delete() } }
    File(context.filesDir, "blured_custom_background.jpg").delete()
}

private fun resetTheme(
    context: Context,
    settings: AppSettingsRepository,
    themeConfig: ThemeConfig,
    cardConfig: CardConfig,
) {
    listOf("home_header.png", "home_background.png").forEach {
        File(context.filesDir, it).delete()
    }
    clearBuiltInBackground(context)
    settings.background.update { it.copy(uri = null, cachedSeedColor = null) }
    themeConfig.customBackgroundUri = null
    themeConfig.backgroundImageLoaded = false
    cardConfig.updateBackground(false)
    cardConfig.save()
    context.getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return if (index == 0) {
        "$bytes B"
    } else {
        String.format(Locale.ROOT, "%.1f %s", value, units[index])
    }
}

@Composable
private fun rememberPreview(base: String, path: String): ImageBitmap? {
    val key = base + path
    var bitmap by remember(key) {
        mutableStateOf(synchronized(previewCache) { previewCache[key] })
    }
    LaunchedEffect(key) {
        if (path.isBlank() || bitmap != null) return@LaunchedEffect
        val url = ThemeStoreNet.url(base, path) ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching { ThemeStoreNet.fetchImage(url, base) }.getOrNull()
        }
        synchronized(previewCache) {
            if (previewCache.size > 80) previewCache.clear()
            previewCache[key] = loaded
        }
        bitmap = loaded
    }
    return bitmap
}

@Composable
fun ThemeStoreOverlay(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkMode = isSystemInDarkTheme()
    val settings = koinInject<AppSettingsRepository>()
    val themeConfig = koinInject<ThemeConfig>()
    val cardConfig = koinInject<CardConfig>()
    val prefs = remember { context.getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE) }
    var base by remember { mutableStateOf(prefs.getString("store_base", ThemeStoreNet.SOURCES.first().first) ?: ThemeStoreNet.SOURCES.first().first) }
    var themes by remember { mutableStateOf<List<StoreTheme>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableIntStateOf(0) }
    var tag by remember { mutableStateOf("All") }
    var selected by remember { mutableStateOf<StoreTheme?>(null) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var showSources by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var cachedThemes by remember { mutableStateOf(ThemeCache.loadThemes(context)) }
    var appliedKey by remember { mutableStateOf(prefs.getString("applied_key", "") ?: "") }
    var fullPreviewPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var fullPreviewIndex by remember { mutableIntStateOf(0) }

    fun reload() {
        loading = true
        error = null
        scope.launch {
            val candidates = listOf(base) +
                ThemeStoreNet.SOURCES.map { it.first }.filter { it != base }
            var found: List<StoreTheme>? = null
            var usedBase = base
            var lastError: Throwable? = null
            for (candidate in candidates) {
                val result = withContext(Dispatchers.IO) {
                    runCatching { ThemeStoreNet.loadCatalog(candidate) }
                }
                result.onSuccess {
                    found = it
                    usedBase = candidate
                }.onFailure { lastError = it }
                if (found != null) break
            }
            val catalog = found
            if (catalog != null) {
                if (usedBase != base) {
                    base = usedBase
                    prefs.edit().putString("store_base", usedBase).apply()
                }
                themes = catalog
                error = null
            } else {
                error = lastError?.message ?: "Failed to load catalog"
            }
            loading = false
        }
    }

    LaunchedEffect(base) { reload() }

    val filtered = remember(themes, cachedThemes, query, sort, tag, showDownloads) {
        val q = query.trim().lowercase(Locale.ROOT)
        val source = if (showDownloads) cachedThemes else themes
        val list = source.filter { theme ->
            val tagMatch = when (tag) {
                "All" -> true

                "Adaptive" -> theme.adaptive

                "Dynamic" -> theme.dynamic

                "r18" -> theme.r18

                else -> theme.tags.any { it.equals(tag, ignoreCase = true) } ||
                    theme.name.contains(tag, ignoreCase = true)
            }
            val searchMatch = q.isEmpty() || theme.name.lowercase(Locale.ROOT).contains(q) ||
                theme.author.lowercase(Locale.ROOT).contains(q) ||
                theme.tags.any { it.lowercase(Locale.ROOT).contains(q) }
            tagMatch && searchMatch
        }
        when (sort) {
            1 -> list.sortedByDescending { it.downloads }
            2 -> list.sortedByDescending { it.updatedAt }
            3 -> list.sortedBy { it.name.lowercase(Locale.ROOT) }
            else -> list.sortedByDescending { it.heat }
        }
    }

    fun install(theme: StoreTheme, dark: Boolean) {
        busy = true
        progress = 0f
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = ThemeCache.getOrDownload(context, base, theme) { p ->
                        scope.launch { progress = p }
                    }
                    val parsed = parseThemePackage(file, dark)
                    val key = "${theme.id}@v${theme.version}"
                    applyTheme(context, parsed, settings, themeConfig, cardConfig, key)
                }
            }
            busy = false
            result.onSuccess {
                appliedKey = prefs.getString("applied_key", "") ?: ""
                cachedThemes = ThemeCache.loadThemes(context)
                Toast.makeText(context, "Applied: ${theme.name}", Toast.LENGTH_SHORT).show()
                selected = null
                onDismiss()
            }.onFailure {
                Toast.makeText(context, it.message ?: "Failed to apply theme", Toast.LENGTH_LONG).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.TwoTone.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Theme Store",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showSources = true }) {
                    Icon(Icons.TwoTone.Palette, contentDescription = "Sources")
                }
                IconButton(onClick = { reload() }) {
                    Icon(Icons.TwoTone.Refresh, contentDescription = "Refresh")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search themes, authors, tags...") },
                leadingIcon = { Icon(Icons.TwoTone.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(listOf("Popular", "Downloads", "Newest", "Name")) { item ->
                    FilterChip(
                        selected = sort == listOf("Popular", "Downloads", "Newest", "Name").indexOf(item),
                        onClick = { sort = listOf("Popular", "Downloads", "Newest", "Name").indexOf(item) },
                        label = { Text(item) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val tagChips = remember(themes, cachedThemes, showDownloads) {
                val source = if (showDownloads) cachedThemes else themes
                val counts = source.flatMap { it.tags }.groupingBy { it.lowercase(Locale.ROOT) }.eachCount()
                val dynamicTags = counts.entries
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                    .take(24)
                    .map { it.key }
                listOf("All", "Adaptive", "Dynamic", "r18") + dynamicTags +
                    listOf("cute", "anime", "light", "dark", "pink", "blue", "minimal", "purple", "gradient")
                        .filter { it.lowercase(Locale.ROOT) !in dynamicTags }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(tagChips + "My Downloads") { item ->
                    FilterChip(
                        selected = chipSelected(item, showDownloads, tag),
                        onClick = {
                            if (item == "My Downloads") {
                                showDownloads = !showDownloads
                            } else {
                                showDownloads = false
                                tag = item
                            }
                        },
                        label = { Text(item) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                loading && !showDownloads -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                error != null && !showDownloads -> Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text = error ?: "", textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = { reload() }) { Text("Retry") }
                    TextButton(onClick = {
                        resetTheme(context, settings, themeConfig, cardConfig)
                        appliedKey = ""
                        Toast.makeText(context, "Theme reset", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }) {
                        Text("Reset applied theme")
                    }
                }

                filtered.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No themes found")
                }

                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = 4.dp,
                    ),
                ) {
                    items(filtered.chunked(2)) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { theme ->
                                Box(modifier = Modifier.weight(1f)) {
                                    ThemeCard(
                                        theme = theme,
                                        base = base,
                                        applied = appliedKey == "${theme.id}@v${theme.version}",
                                        onClick = { selected = theme },
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            TextButton(onClick = {
                                resetTheme(context, settings, themeConfig, cardConfig)
                                appliedKey = ""
                                Toast.makeText(context, "Theme reset", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }) {
                                Text("Reset applied theme")
                            }
                        }
                    }
                }
            }
        }

        selected?.let { theme ->
            AlertDialog(
                onDismissRequest = { if (!busy) selected = null },
                title = { Text(theme.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                text = {
                    Column {
                        val previewPaths = remember(theme) {
                            (listOf(theme.previewPath) + theme.screenshotPaths)
                                .filter { it.isNotBlank() }
                                .distinct()
                        }
                        ThemePreviewStrip(
                            paths = previewPaths,
                            base = base,
                            onOpenFull = { index ->
                                fullPreviewPaths = previewPaths
                                fullPreviewIndex = index
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("by ${theme.author} · v${theme.version}", fontSize = 12.sp)
                        Text(
                            text = "${formatBytes(theme.size)} · ${theme.downloads} downloads" +
                                if (theme.adaptive) " · Adaptive" else "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (theme.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(theme.description, fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                        if (busy) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("${(progress * 100).toInt()}%", fontSize = 11.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = { install(theme, darkMode) }) {
                        val isApplied = appliedKey == "${theme.id}@v${theme.version}"
                        Text(if (isApplied) "Re-apply" else "Download & Apply")
                    }
                },
                dismissButton = {
                    TextButton(enabled = !busy, onClick = { selected = null }) { Text("Close") }
                },
            )
        }

        if (showSources) {
            AlertDialog(
                onDismissRequest = { showSources = false },
                title = { Text("Theme source") },
                text = {
                    Column {
                        ThemeStoreNet.SOURCES.forEach { (url, label) ->
                            TextButton(onClick = {
                                base = url
                                prefs.edit().putString("store_base", url).apply()
                                showSources = false
                            }) {
                                Text(if (url == base) "$label (active)" else label)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSources = false }) { Text("Close") }
                },
            )
        }

        if (fullPreviewPaths.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { fullPreviewPaths = emptyList() },
                contentAlignment = Alignment.Center,
            ) {
                val current = fullPreviewPaths.getOrElse(fullPreviewIndex) { "" }
                val image = rememberPreview(base, current)
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CircularProgressIndicator()
                }
                IconButton(
                    onClick = { fullPreviewPaths = emptyList() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp),
                ) {
                    Icon(Icons.TwoTone.Close, contentDescription = "Close", tint = Color.White)
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (fullPreviewPaths.size > 1) {
                        TextButton(onClick = {
                            fullPreviewIndex = (fullPreviewIndex - 1 + fullPreviewPaths.size) % fullPreviewPaths.size
                        }) {
                            Text("Prev", color = Color.White)
                        }
                    }
                    Text(
                        text = "${fullPreviewIndex + 1} / ${fullPreviewPaths.size}",
                        fontSize = 12.sp,
                        color = Color.White,
                    )
                    if (fullPreviewPaths.size > 1) {
                        TextButton(onClick = {
                            fullPreviewIndex = (fullPreviewIndex + 1) % fullPreviewPaths.size
                        }) {
                            Text("Next", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewStrip(
    paths: List<String>,
    base: String,
    onOpenFull: (Int) -> Unit,
) {
    var index by remember(paths) { mutableIntStateOf(0) }
    val current = paths.getOrElse(index) { "" }
    val bitmap = rememberPreview(base, current)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF10214A), Color(0xFF28559A))))
            .clickable { onOpenFull(index) },
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
    }
    if (paths.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { index = (index - 1 + paths.size) % paths.size }) {
                Text("Prev")
            }
            Text("${index + 1} / ${paths.size}", fontSize = 11.sp)
            TextButton(onClick = { index = (index + 1) % paths.size }) {
                Text("Next")
            }
        }
    }
}

private fun chipSelected(item: String, showDownloads: Boolean, tag: String): Boolean {
    if (item == "My Downloads") return showDownloads
    return !showDownloads && tag == item
}

@Composable
private fun ThemeCard(
    theme: StoreTheme,
    base: String,
    applied: Boolean,
    onClick: () -> Unit,
) {
    val preview = rememberPreview(base, theme.previewPath)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF10214A), Color(0xFF28559A)))),
            ) {
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (applied) {
                    Text(
                        text = "Applied",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .padding(8.dp)
                            .background(Color(0xFF1F9D55), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                } else if (theme.r18) {
                    Text(
                        text = "18+",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .padding(8.dp)
                            .background(Color(0xFFB3261E).copy(alpha = 0.85f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                } else if (theme.adaptive) {
                    Text(
                        text = "Adaptive",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = formatBytes(theme.size),
                    fontSize = 10.sp,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = theme.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${theme.author} · ${theme.downloads}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
