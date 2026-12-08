package com.christmasplus.tv.data

import com.christmasplus.tv.launch.Services
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/** A labelled row of titles on a screen. */
data class Shelf(val key: String, val label: String, val titles: List<Title>)

enum class Section(val label: String) {
    Home("Home"),
    Movies("Movies"),
    Shows("TV & Specials"),
    Free("Free"),
    Music("Music & Yule Logs"),
    MyList("My List"),
}

/** Builds the rows for each section. Kept free of Android code so it can be unit tested. */
object Shelves {

    fun build(section: Section, all: List<Title>, myList: Set<String>, myServices: Set<String>): List<Shelf> {
        val watchable = all.filter { it.type !in setOf("music", "ambience", "channel") }
        fun genre(g: String, from: List<Title> = watchable) = from.filter { g in it.genres }
        fun shelf(key: String, label: String, titles: List<Title>) = Shelf(key, label, titles)

        val shelves = when (section) {
            Section.Home -> listOf(
                shelf("mylist", "My List", all.filter { it.id in myList }),
                shelf("featured", "Featured This Season", all.filter { it.featured }),
                shelf("classic", "Timeless Classics", genre("classic").sortedBy { it.year ?: 0 }),
                shelf("animated", "Animated & Kids", (genre("animated") + genre("kids")).distinct().byTitle()),
                shelf("family", "Family Movie Night", genre("family").byTitle()),
                shelf("romance", "Holiday Romance", genre("romance").byTitle()),
                shelf("comedy", "Holiday Comedies", genre("comedy").byTitle()),
                shelf("specials", "TV Specials", all.filter { it.type == "special" }.byTitle()),
                shelf("series", "Holiday Series", all.filter { it.type == "series" }.byTitle()),
                shelf("free", "Free to Watch", watchable.filter { it.isFree }.byTitle()),
                shelf("channels", "Free 24/7 Holiday Channels", all.filter { it.type == "channel" }),
                shelf("music", "Music & Yule Logs", all.filter { it.type in setOf("music", "ambience") }),
            ) + serviceShelves(all, myServices)

            Section.Movies -> {
                val movies = all.filter { it.type == "movie" }
                listOf(
                    shelf("m-classic", "Classics", genre("classic", movies).sortedBy { it.year ?: 0 }),
                    shelf("m-family", "Family", genre("family", movies).byTitle()),
                    shelf("m-animated", "Animated", genre("animated", movies).byTitle()),
                    shelf("m-comedy", "Comedy", genre("comedy", movies).byTitle()),
                    shelf("m-romance", "Romance", genre("romance", movies).byTitle()),
                    shelf("m-drama", "Drama", genre("drama", movies).byTitle()),
                    shelf("m-musical", "Musicals", genre("musical", movies).byTitle()),
                    shelf("m-new", "Newest", movies.filter { (it.year ?: 0) >= 2020 }.sortedByDescending { it.year ?: 0 }),
                    shelf("m-all", "All Movies A–Z", movies.byTitle()),
                )
            }

            Section.Shows -> listOf(
                shelf("s-specials", "TV Specials", all.filter { it.type == "special" }.byTitle()),
                shelf("s-series", "Series", all.filter { it.type == "series" }.byTitle()),
                shelf("s-shorts", "Shorts & Cartoons", all.filter { it.type == "short" }.byTitle()),
            )

            Section.Free -> listOf(
                shelf("f-youtube", "Free on YouTube", watchable.onService("youtube")),
                shelf("f-tubi", "Free on Tubi", watchable.onService("tubi")),
                shelf("f-channels", "24/7 Holiday Channels", all.filter { it.type == "channel" }),
                shelf("f-pluto", "Free on Pluto TV", watchable.onService("pluto")),
                shelf("f-classic", "Free Classics", watchable.filter { it.isFree && "classic" in it.genres }.sortedBy { it.year ?: 0 }),
                shelf("f-music", "Music & Yule Logs", all.filter { it.type in setOf("music", "ambience") }),
            )

            Section.Music -> listOf(
                shelf("mu-ambience", "Yule Logs & Ambience", all.filter { it.type == "ambience" }),
                shelf("mu-music", "Holiday Music", all.filter { it.type == "music" }),
            )

            Section.MyList -> listOf(
                shelf("l-all", "My List", all.filter { it.id in myList }.byTitle()),
            )
        }
        return shelves.filter { it.titles.isNotEmpty() }
    }

    private fun serviceShelves(all: List<Title>, myServices: Set<String>): List<Shelf> =
        Services.all
            .sortedBy { Services.order(it.key, myServices) }
            .map { s -> Shelf("svc-${s.key}", "On ${s.name}", all.onService(s.key)) }

    private fun List<Title>.onService(key: String) = filter { t -> t.sources.any { it.service == key } }.byTitle()

    private fun List<Title>.byTitle() = sortedBy { it.title.removePrefix("The ").removePrefix("A ").lowercase() }

    fun search(all: List<Title>, query: String): List<Title> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return all.filter { t ->
            t.title.lowercase().contains(q) ||
                t.description.lowercase().contains(q) ||
                t.genres.any { it.contains(q) } ||
                t.sources.any { Services[it.service].name.lowercase().contains(q) } ||
                t.year?.toString() == q
        }.sortedBy { if (it.title.lowercase().startsWith(q)) 0 else if (it.title.lowercase().contains(q)) 1 else 2 }
    }

    /** Titles that share genres with [title], most overlap first. */
    fun moreLike(all: List<Title>, title: Title, limit: Int = 15): List<Title> =
        all.asSequence()
            .filter { it.id != title.id }
            .map { it to it.genres.count { g -> g in title.genres } + (if (it.type == title.type) 1 else 0) }
            .filter { it.second > 1 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
            .toList()

    /** "17 sleeps until Christmas", "Christmas Eve!", "Merry Christmas!" (java.time needs API 26, so Calendar). */
    fun countdown(now: Calendar = Calendar.getInstance()): String =
        countdown(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))

    fun countdown(year: Int, month: Int, day: Int): String {
        fun dayNumber(y: Int, m: Int, d: Int): Long =
            GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, d) }.timeInMillis / 86_400_000L
        val today = dayNumber(year, month, day)
        var xmas = dayNumber(year, 12, 25)
        if (today > xmas) xmas = dayNumber(year + 1, 12, 25)
        return when (val days = xmas - today) {
            0L -> "Merry Christmas!"
            1L -> "Christmas Eve \u2014 1 sleep to go!"
            else -> "$days sleeps until Christmas"
        }
    }
}
