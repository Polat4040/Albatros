package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryFilterSelectionTest {
    @Test
    fun preservesSelectedCategoryWhenItStillExistsIgnoringCase() {
        assertEquals("News", CategoryFilterSelection.reconcile("news", listOf(entry("News"))))
    }

    @Test
    fun clearsSelectedCategoryWhenItDisappearsFromRefreshedPlaylist() {
        assertNull(CategoryFilterSelection.reconcile("Sports", listOf(entry("News"))))
    }

    @Test
    fun treatsBlankGroupsAsTheOtherCategory() {
        assertEquals("Diğer", CategoryFilterSelection.reconcile("diğer", listOf(entry(null))))
    }

    private fun entry(group: String?) = M3uEntry(
        name = "Channel",
        url = "https://example.test/stream",
        durationSeconds = null,
        group = group,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )
}
