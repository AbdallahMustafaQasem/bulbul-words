package com.amq.bulbulwords.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** One of the developer's apps, as listed by the live apps API. */
class DevApp(
    val packageName: String,
    val name: String,
    val description: String,
    val live: Boolean,
    val icon: String,
    val storeUrl: String,
    val marketUrl: String,
)

/**
 * The developer's other apps, loaded from the live API so the list updates without an app release.
 * The last good response is cached in filesDir for offline use; this app is always filtered out.
 */
object MoreApps {
    private const val API_URL = "https://syntaxerror-apps.web.app/api/apps"
    private const val CACHE_FILE = "more_apps.json"

    fun cached(context: Context): List<DevApp>? =
        File(context.filesDir, CACHE_FILE).takeIf { it.exists() }
            ?.let { runCatching { parse(it.readText(), context.packageName) }.getOrNull() }

    suspend fun refresh(context: Context): List<DevApp> = withContext(Dispatchers.IO) {
        val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 10_000
        }
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val apps = parse(body, context.packageName)
            File(context.filesDir, CACHE_FILE).writeText(body)
            apps
        } finally { conn.disconnect() }
    }

    private fun parse(json: String, ownPackage: String): List<DevApp> {
        val arr = JSONObject(json).getJSONArray("apps")
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map {
            val pkg = it.getString("packageName")
            DevApp(
                packageName = pkg,
                name = it.optString("name", pkg),
                description = it.optString("description"),
                live = it.optString("status", "live") != "review",
                icon = it.optString("icon"),
                storeUrl = it.optString("storeUrl", "https://play.google.com/store/apps/details?id=$pkg"),
                marketUrl = it.optString("marketUrl", "market://details?id=$pkg"),
            )
        }.filter { it.packageName != ownPackage }
    }
}

/** App icons from the API: memory LRU plus a disk copy in cacheDir so they show offline too. */
object IconLoader {
    private val memory = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    suspend fun load(context: Context, url: String): Bitmap? = memory.get(url) ?: withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.cacheDir, "icon_" + url.hashCode() + ".png")
            if (!file.exists()) {
                val tmp = File(file.path + ".tmp")
                URL(url).openStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
                tmp.renameTo(file)
            }
            BitmapFactory.decodeFile(file.path)?.also { memory.put(url, it) }
        }.getOrNull()
    }
}
