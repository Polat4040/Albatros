package com.polat.albatros40.media

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class M3uEntryIdentityTest {
    @Test
    fun embeddedSeparatorsCannotMakeDifferentChannelMetadataShareAnIdentity() {
        val first = entry(name = "News\u0000Sports", group = "World")
        val second = entry(name = "News", group = "Sports\u0000World")

        assertNotEquals(M3uEntryIdentity.forEntry(first), M3uEntryIdentity.forEntry(second))
    }

    @Test
    fun identityRemainsStableForTheSameChannel() {
        val first = entry(name = "News", group = "World")
        val second = entry(name = "News", group = "World")

        assertEquals(M3uEntryIdentity.forEntry(first), M3uEntryIdentity.forEntry(second))
    }

    private fun entry(name: String, group: String) = M3uEntry(
        name = name,
        url = "https://example.test/live",
        durationSeconds = null,
        group = group,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )
}
