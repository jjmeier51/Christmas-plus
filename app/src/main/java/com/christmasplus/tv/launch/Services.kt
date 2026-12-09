package com.christmasplus.tv.launch

import androidx.compose.ui.graphics.Color

/**
 * A streaming service the app can hand off to.
 *
 * @param packages Android package names of the service's app, Fire TV build first.
 * @param appstoreId package to open in the Amazon Appstore when the app isn't installed.
 */
data class StreamingService(
    val key: String,
    val name: String,
    val color: Color,
    val packages: List<String>,
    val free: Boolean = false,
) {
    val appstoreId: String get() = packages.first()
}

object Services {
    val all = listOf(
        StreamingService("netflix", "Netflix", Color(0xFFE50914), listOf("com.netflix.ninja")),
        StreamingService("prime", "Prime Video", Color(0xFF1A98FF), listOf("com.amazon.firebat", "com.amazon.avod", "com.amazon.avod.thirdpartyclient")),
        StreamingService("disney", "Disney+", Color(0xFF113CCF), listOf("com.disney.disneyplus")),
        StreamingService("hulu", "Hulu", Color(0xFF1CE783), listOf("com.hulu.plus", "com.hulu.livingroomplus")),
        StreamingService("max", "HBO Max", Color(0xFF5822B4), listOf("com.wbd.stream", "com.hbo.hbonow")),
        StreamingService("peacock", "Peacock", Color(0xFFF5C518), listOf("com.peacocktv.peacockandroid")),
        StreamingService("paramount", "Paramount+", Color(0xFF0064FF), listOf("com.cbs.ott", "com.cbs.app")),
        StreamingService("appletv", "Apple TV", Color(0xFFB0B0B0), listOf("com.apple.atve.amazon.appletv", "com.apple.atve.androidtv.appletv")),
        StreamingService("youtube", "YouTube", Color(0xFFFF0033), listOf("com.amazon.firetv.youtube", "com.google.android.youtube.tv", "com.google.android.youtube"), free = true),
        StreamingService("tubi", "Tubi", Color(0xFFFF5E1A), listOf("com.tubitv", "com.tubitv.ott"), free = true),
        StreamingService("pluto", "Pluto TV", Color(0xFFFFE01A), listOf("tv.pluto.android"), free = true),
        StreamingService("hallmark", "Hallmark+", Color(0xFFB08D57), listOf("com.feeln.androidapp", "com.feeln.android")),
        StreamingService("roku", "The Roku Channel", Color(0xFF6C3C97), listOf("com.roku.web.trc"), free = true),
        StreamingService("plex", "Plex", Color(0xFFE5A00D), listOf("com.plexapp.android"), free = true),
    )

    private val byKey = all.associateBy { it.key }

    operator fun get(key: String): StreamingService =
        byKey[key] ?: StreamingService(key, key.replaceFirstChar { it.uppercase() }, Color.Gray, emptyList())

    /** Display order: the user's services first, then free ones, then the rest. */
    fun order(key: String, mine: Set<String>): Int {
        val idx = all.indexOfFirst { it.key == key }.let { if (it < 0) 99 else it }
        return when {
            key in mine -> idx
            byKey[key]?.free == true -> 100 + idx
            else -> 200 + idx
        }
    }
}
