package com.christmasplus.tv

import com.christmasplus.tv.data.Catalog
import com.christmasplus.tv.data.Section
import com.christmasplus.tv.data.Shelves
import com.christmasplus.tv.data.youTubeId
import com.christmasplus.tv.launch.Services
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogTest {

    private val catalog: Catalog by lazy {
        val json = Json { ignoreUnknownKeys = true }
        json.decodeFromString(Catalog.serializer(), File("src/main/assets/catalog.json").readText())
    }

    @Test fun bundledCatalogParses() {
        assertTrue("catalog should have titles", catalog.titles.size > 50)
        assertEquals(catalog.titles.size, catalog.titles.map { it.id }.toSet().size)
    }

    @Test fun everySourceUsesAKnownService() {
        val known = Services.all.map { it.key }.toSet()
        catalog.titles.flatMap { it.sources }.forEach {
            assertTrue("unknown service ${it.service}", it.service in known)
        }
    }

    @Test fun homeHasRowsAndFeatured() {
        val shelves = Shelves.build(Section.Home, catalog.titles, emptySet(), emptySet())
        assertTrue(shelves.size >= 5)
        assertTrue(catalog.titles.any { it.featured })
    }

    @Test fun picksComeFirstInOrder() {
        val first = Shelves.build(Section.Home, catalog.titles, emptySet(), emptySet()).first()
        assertEquals("picks", first.key)
        assertEquals("elf-2003", first.titles.first().id)
        assertEquals(first.titles.map { it.pick }, first.titles.map { it.pick }.sorted())
    }

    @Test fun everyRequestedShowHasEpisodes() {
        val shows = catalog.titles.filter { it.isEpisode }.mapNotNull { it.show }.toSet()
        listOf("Friends", "Seinfeld", "The Office", "How I Met Your Mother", "Desperate Housewives", "Lizzie McGuire", "Even Stevens")
            .forEach { assertTrue("no episodes for $it", it in shows) }
        val tv = Shelves.build(Section.Shows, catalog.titles, emptySet(), emptySet())
        assertTrue(tv.any { it.label.startsWith("Friends") })
    }

    @Test fun searchFindsByTitle() {
        val results = Shelves.search(catalog.titles, "grinch")
        assertTrue(results.isNotEmpty())
        assertTrue(results.first().title.contains("Grinch", ignoreCase = true))
    }

    @Test fun countdown() {
        assertEquals("17 sleeps until Christmas", Shelves.countdown(2026, 12, 8))
        assertEquals("Christmas Eve — 1 sleep to go!", Shelves.countdown(2026, 12, 24))
        assertEquals("Merry Christmas!", Shelves.countdown(2026, 12, 25))
        assertEquals("364 sleeps until Christmas", Shelves.countdown(2026, 12, 26))
    }

    @Test fun youTubeIds() {
        assertEquals("yXQViqx6GMY", youTubeId("https://www.youtube.com/watch?v=yXQViqx6GMY"))
        assertEquals("yXQViqx6GMY", youTubeId("https://youtu.be/yXQViqx6GMY"))
        assertNull(youTubeId("https://www.netflix.com/title/80183187"))
    }
}
