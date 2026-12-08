package com.christmasplus.tv.data

import kotlinx.serialization.Serializable

/** The whole content list, stored in assets/catalog.json. */
@Serializable
data class Catalog(
    val version: Int = 1,
    val updated: String = "",
    val titles: List<Title> = emptyList(),
)

/** One movie, show, special, music video or yule log. */
@Serializable
data class Title(
    val id: String,
    val title: String,
    val year: Int? = null,
    /** movie | series | special | short | music | ambience | channel (a 24/7 live channel) */
    val type: String = "movie",
    /** classic, animated, family, comedy, romance, drama, musical, kids, music, ambience */
    val genres: List<String> = emptyList(),
    val rating: String? = null,
    val runtimeMinutes: Int? = null,
    val description: String = "",
    val sources: List<Source> = emptyList(),
    /** Optional poster/thumbnail URL. YouTube titles get a thumbnail automatically. */
    val image: String? = null,
    val featured: Boolean = false,
) {
    val isFree: Boolean get() = sources.any { it.service in FREE_SERVICES }

    /** Best image to show for this title, if any. */
    val imageUrl: String?
        get() = image ?: sources.firstNotNullOfOrNull { s ->
            if (s.service == "youtube") youTubeId(s.url)?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" } else null
        }

    val metaLine: String
        get() = buildList {
            year?.let { add(it.toString()) }
            rating?.let { add(it) }
            runtimeMinutes?.let { m -> add(if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m") }
            add(TYPE_LABELS[type] ?: type.replaceFirstChar { it.uppercase() })
        }.joinToString("  •  ")

    companion object {
        val FREE_SERVICES = setOf("youtube", "tubi", "pluto")
        val TYPE_LABELS = mapOf(
            "movie" to "Movie",
            "series" to "Series",
            "special" to "TV Special",
            "short" to "Short",
            "music" to "Music",
            "ambience" to "Ambience",
            "channel" to "Live Channel",
        )
    }
}

/** Where a title can be watched: a service key (see Services.kt) and a link into that service. */
@Serializable
data class Source(
    val service: String,
    val url: String,
    val note: String? = null,
)

private val YT_PATTERNS = listOf(
    Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
    Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
    Regex("""youtube\.com/(?:embed|shorts|live)/([A-Za-z0-9_-]{11})"""),
)

fun youTubeId(url: String): String? =
    YT_PATTERNS.firstNotNullOfOrNull { it.find(url)?.groupValues?.get(1) }
