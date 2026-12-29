package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAutoCategoryTest {
    @Test
    fun detectsTurkishAndEnglishRadioLabelsInNameOrGroup() {
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(name = "Haber", group = "Radyo")))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(name = "Radio One", group = "Music")))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(name = "Jazz FM", group = null)))
    }

    @Test
    fun matchesFmAsASeparateTokenRatherThanInsideAnotherWord() {
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(name = "FM 90.5", group = null)))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "FMX News", group = "TV")))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "Family TV", group = "Entertainment")))
    }

    @Test
    fun doesNotClassifyOrdinaryTelevisionChannelsAsRadio() {
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "National News", group = "General")))
    }

    private fun entry(name: String, group: String?) = M3uEntry(
        name = name,
        url = "https://example.test/stream",
        durationSeconds = null,
        group = group,
        tvgId = null,
        logoUrl = null,
        attributes = emptyMap()
    )
}
