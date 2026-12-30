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
    fun doesNotTreatRadioAsPartOfAnUnrelatedChannelName() {
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "Radiohead", group = "Music")))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "Radyoaktif", group = "Drama")))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(name = "Radio-1", group = "Music")))
    }

    @Test
    fun matchesFmAsASeparateTokenRatherThanInsideAnotherWord() {
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(name = "FM 90.5", group = null)))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "FMX News", group = "TV")))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "Family TV", group = "Entertainment")))
    }

    @Test
    fun detectsExplicitRadioMetadataFromM3uAttributes() {
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("radio" to "true"))))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("tvg-type" to "radio"))))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("genre" to "News Radio"))))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("category" to "FM"))))
    }

    @Test
    fun detectsExplicitAudioStreamTypesAsRadio() {
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("tvg-type" to "audio"))))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("media-type" to "audio/mpeg"))))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("content_type" to "audio/aac"))))
    }

    @Test
    fun normalizesMetadataKeyWhitespaceAndCase() {
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf(" RADIO " to " YES "))))
        assertTrue(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf(" MEDIA-TYPE " to "audio/mpeg"))))
    }

    @Test
    fun ignoresUnrelatedMetadataAndFalseRadioFlags() {
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("radio" to "false"))))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("tvg-type" to "television"))))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(attributes = mapOf("tvg-logo" to "https://example.test/radio.png"))))
        assertFalse(AndroidAutoCategory.isRadioEntry(entry(name = "National News", group = "General")))
    }

    private fun entry(
        name: String = "Sample channel",
        group: String? = null,
        attributes: Map<String, String> = emptyMap()
    ) = M3uEntry(
        name = name,
        url = "https://example.test/stream",
        durationSeconds = null,
        group = group,
        tvgId = null,
        logoUrl = null,
        attributes = attributes
    )
}
