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
    Shows("TV Shows"),
    Hallmark("Hallmark"),
    Free("Free"),
    Music("Music"),
    MyList("My List"),
}

/** Builds the rows for each section. Kept free of Android code so it can be unit tested. */
object Shelves {

    private val NON_VIDEO = setOf("music", "ambience", "channel")

    fun build(section: Section, all: List<Title>, myList: Set<String>, myServices: Set<String>): List<Shelf> {
        val watchable = all.filter { it.type !in NON_VIDEO && !it.isEpisode }
        val films = watchable.filter { !it.isHallmark }
        fun genre(g: String, from: List<Title> = films) = from.filter { g in it.genres }
        fun shelf(key: String, label: String, titles: List<Title>) = Shelf(key, label, titles)
        val picks = all.filter { it.pick > 0 }.sortedBy { it.pick }
        val episodes = all.filter { it.isEpisode }
        val hallmark = watchable.filter { it.isHallmark }

        val shelves = when (section) {
            Section.Home -> listOf(
                shelf("picks", "Your Picks", picks),
                shelf("mylist", "My List", all.filter { it.id in myList }),
                shelf("featured", "Featured This Season", all.filter { it.featured }),
                shelf("episodes", "Holiday Episodes of Your Favorite Shows", episodes.byShowThenEpisode()),
                shelf("hallmark", "Hallmark Christmas", hallmark.sortedByDescending { it.year ?: 0 }.take(40)),
                shelf("classic", "Christmas Classics", genre("classic").classicsFirst()),
                shelf("family", "Family Movie Night", genre("family").byTitle()),
                shelf("animated", "Animated & Kids", (genre("animated") + genre("kids")).distinct().byTitle()),
                shelf("comedy", "Holiday Comedies", genre("comedy").byTitle()),
                shelf("romance", "Holiday Romance", genre("romance").byTitle()),
                shelf("specials", "TV Specials", all.filter { it.type == "special" }.byTitle()),
                shelf("new", "New This Year", watchable.filter { (it.year ?: 0) >= 2025 }.sortedByDescending { it.year ?: 0 }),
                shelf("free", "Free to Watch", watchable.filter { it.isFree }.byTitle()),
                shelf("channels", "Free 24/7 Holiday Channels", all.filter { it.type == "channel" }),
                shelf("music", "Music & Yule Logs", all.filter { it.type in setOf("music", "ambience") }),
            ) + serviceShelves(watchable, myServices)

            Section.Movies -> {
                val movies = films.filter { it.type == "movie" }
                listOf(
                    shelf("m-picks", "Your Picks", picks.filter { it.type == "movie" }),
                    shelf("m-classic", "Classics", genre("classic", movies).classicsFirst()),
                    shelf("m-family", "Family", genre("family", movies).byTitle()),
                    shelf("m-comedy", "Comedy", genre("comedy", movies).byTitle()),
                    shelf("m-animated", "Animated", genre("animated", movies).byTitle()),
                    shelf("m-romance", "Romance", genre("romance", movies).byTitle()),
                    shelf("m-drama", "Drama", genre("drama", movies).byTitle()),
                    shelf("m-musical", "Musicals", genre("musical", movies).byTitle()),
                    shelf("m-new", "Newest", movies.filter { (it.year ?: 0) >= 2020 }.sortedByDescending { it.year ?: 0 }),
                    shelf("m-all", "All Movies A–Z", movies.byTitle()),
                )
            }

            Section.Shows -> {
                val byShow = episodes.byShowThenEpisode().groupBy { it.show ?: "" }
                byShow.map { (show, eps) -> shelf("show-$show", "$show · Holiday Episodes", eps.byShowThenEpisode()) } + listOf(
                    shelf("s-specials", "TV Specials", all.filter { it.type == "special" }.byTitle()),
                    shelf("s-series", "Holiday Series", all.filter { it.type == "series" }.byTitle()),
                    shelf("s-shorts", "Shorts & Cartoons", all.filter { it.type == "short" }.byTitle()),
                )
            }

            Section.Hallmark -> {
                val byYear = hallmark.groupBy { it.year ?: 0 }.toSortedMap(compareByDescending { it })
                listOf(shelf("h-mystery", "Hallmark Mystery Holiday Movies", hallmark.filter { it.network?.contains("Myster") == true }.sortedByDescending { it.year ?: 0 })) +
                    byYear.map { (year, list) ->
                        shelf("h-$year", if (year > 0) "Hallmark Christmas $year" else "More Hallmark Christmas", list.byTitle())
                    }
            }

            Section.Free -> listOf(
                shelf("f-youtube", "Free on YouTube", watchable.onService("youtube")),
                shelf("f-tubi", "Free on Tubi", watchable.onService("tubi")),
                shelf("f-roku", "Free on The Roku Channel", watchable.onService("roku")),
                shelf("f-plex", "Free on Plex", watchable.onService("plex")),
                shelf("f-channels", "24/7 Holiday Channels", all.filter { it.type == "channel" }),
                shelf("f-classic", "Free Classics", watchable.filter { it.isFree && "classic" in it.genres }.sortedBy { it.year ?: 0 }),
                shelf("f-music", "Music & Yule Logs", all.filter { it.type in setOf("music", "ambience") }),
            )

            Section.Music -> listOf(
                shelf("mu-ambience", "Yule Logs & Ambience", all.filter { it.type == "ambience" }),
                shelf("mu-music", "Holiday Music", all.filter { it.type == "music" }),
                shelf("mu-channels", "Music Channels", all.filter { it.type == "channel" && "music" in it.genres }),
            )

            Section.MyList -> listOf(
                shelf("l-all", "My List", all.filter { it.id in myList }.byTitle()),
            )
        }
        return shelves.filter { it.titles.isNotEmpty() }
    }

    /** Well-known feature films first (picks, featured), then the rest by year. */
    private fun List<Title>.classicsFirst() =
        filter { it.type != "short" }.sortedWith(
            compareByDescending<Title> { it.pick > 0 || it.featured }.thenBy { it.year ?: 0 }
        )

    /** The shows asked for, in the order asked; any others follow alphabetically. */
    private val SHOW_ORDER = listOf(
        "Lizzie McGuire", "Even Stevens", "Friends", "Seinfeld", "Desperate Housewives",
        "The Office", "How I Met Your Mother",
    )

    private fun showRank(show: String?) = SHOW_ORDER.indexOf(show).let { if (it < 0) SHOW_ORDER.size else it }

    private fun List<Title>.byShowThenEpisode() =
        sortedWith(compareBy<Title>({ showRank(it.show) }, { it.show }, { it.season ?: 0 }, { it.episode ?: 0 }))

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
                t.show?.lowercase()?.contains(q) == true ||
                t.network?.lowercase()?.contains(q) == true ||
                t.year?.toString() == q
        }.sortedBy { if (it.title.lowercase().startsWith(q)) 0 else if (it.title.lowercase().contains(q)) 1 else 2 }
    }

    /** Titles that share genres with [title], most overlap first. */
    fun moreLike(all: List<Title>, title: Title, limit: Int = 15): List<Title> =
        if (title.isEpisode) all.filter { it.show == title.show && it.id != title.id }.byShowThenEpisode()
        else all.asSequence()
            .filter { !it.isEpisode }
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
