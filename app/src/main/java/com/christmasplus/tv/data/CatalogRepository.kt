package com.christmasplus.tv.data

import android.content.Context
import android.util.Log
import com.christmasplus.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads the catalog. Order of preference:
 *  1. whichever of the bundled asset / last downloaded copy has the higher version
 *  2. then, in the background, a newer copy from [BuildConfig.CATALOG_URL] if one exists
 *
 * This lets the content list be updated (new titles, fixed links) by pushing a new
 * catalog.json to GitHub, without reinstalling the app on the TV.
 */
class CatalogRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val cacheFile get() = File(context.filesDir, "catalog.json")

    suspend fun loadLocal(): Catalog = withContext(Dispatchers.IO) {
        val bundled = runCatching {
            context.assets.open("catalog.json").bufferedReader().use { parse(it.readText()) }
        }.getOrElse {
            Log.e(TAG, "Bundled catalog failed to load", it)
            Catalog()
        }
        val cached = runCatching { if (cacheFile.exists()) parse(cacheFile.readText()) else null }.getOrNull()
        if (cached != null && cached.version > bundled.version && cached.titles.isNotEmpty()) cached else bundled
    }

    /** Returns a newer catalog from the network, or null if none / offline. */
    suspend fun fetchRemote(current: Catalog): Catalog? = withContext(Dispatchers.IO) {
        val url = BuildConfig.CATALOG_URL
        if (url.isBlank()) return@withContext null
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 15_000
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val remote = parse(text)
                if (remote.version > current.version && remote.titles.isNotEmpty()) {
                    cacheFile.writeText(text)
                    remote
                } else null
            } finally {
                conn.disconnect()
            }
        }.onFailure { Log.w(TAG, "Remote catalog check failed: ${it.message}") }.getOrNull()
    }

    private fun parse(text: String): Catalog = json.decodeFromString(Catalog.serializer(), text)

    companion object {
        private const val TAG = "CatalogRepository"
    }
}
