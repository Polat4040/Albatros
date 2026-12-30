package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceCommandPolicyTest {
    @Test fun recognizesHomeAndPlaybackCommands() {
        assertEquals(VoiceCommandPolicy.Action.HOME, VoiceCommandPolicy.parse("Anasayfaya dön")?.action)
        assertEquals(VoiceCommandPolicy.Action.PLAY, VoiceCommandPolicy.parse("Oynat")?.action)
        assertEquals(VoiceCommandPolicy.Action.PAUSE, VoiceCommandPolicy.parse("Duraklat")?.action)
        assertEquals(VoiceCommandPolicy.Action.NEXT, VoiceCommandPolicy.parse("Sonraki kanal")?.action)
        assertEquals(VoiceCommandPolicy.Action.PREVIOUS, VoiceCommandPolicy.parse("Önceki kanal")?.action)
    }

    @Test fun recognizesGpsWeatherQuestions() {
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Hava durumu")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Hava nasıl?")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Bugün hava nasıl")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Hava kaç derece")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Sıcaklık kaç")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Dışarıda hava nasıl")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Yağmur yağacak mı")?.action)
        assertEquals(VoiceCommandPolicy.Action.WEATHER, VoiceCommandPolicy.parse("Hava bugün nasıl")?.action)
    }

    @Test fun recognizesFirstTvAndRadio() {
        assertEquals(VoiceCommandPolicy.Action.OPEN_FIRST_TV, VoiceCommandPolicy.parse("TV aç")?.action)
        assertEquals(VoiceCommandPolicy.Action.OPEN_FIRST_TV, VoiceCommandPolicy.parse("Televizyonu aç")?.action)
        assertEquals(VoiceCommandPolicy.Action.OPEN_FIRST_TV, VoiceCommandPolicy.parse("TV yi başlat")?.action)
        assertEquals(VoiceCommandPolicy.Action.OPEN_FIRST_RADIO, VoiceCommandPolicy.parse("Radyo aç")?.action)
        assertEquals(VoiceCommandPolicy.Action.OPEN_FIRST_RADIO, VoiceCommandPolicy.parse("Radyoyu aç")?.action)
    }

    @Test fun extractsNamedChannelsAndRadioStations() {
        val tv = VoiceCommandPolicy.parse("Kanal D'yi aç")
        assertEquals(VoiceCommandPolicy.Action.OPEN_TV_NAMED, tv?.action)
        assertEquals("D", tv?.query)
        val radio = VoiceCommandPolicy.parse("Radyo Power Türk aç")
        assertEquals(VoiceCommandPolicy.Action.OPEN_RADIO_NAMED, radio?.action)
        assertEquals("Power Türk", radio?.query)
        val radioSuffix = VoiceCommandPolicy.parse("Power Türk radyosunu aç")
        assertEquals(VoiceCommandPolicy.Action.OPEN_RADIO_NAMED, radioSuffix?.action)
        assertEquals("Power Türk", radioSuffix?.query)
        val radioAfterPrefix = VoiceCommandPolicy.parse("Radyo aç Power Türk")
        assertEquals(VoiceCommandPolicy.Action.OPEN_RADIO_NAMED, radioAfterPrefix?.action)
        assertEquals("Power Türk", radioAfterPrefix?.query)
        val tvAfterPrefix = VoiceCommandPolicy.parse("TV aç Kanal D")
        assertEquals(VoiceCommandPolicy.Action.OPEN_TV_NAMED, tvAfterPrefix?.action)
        assertEquals("D", tvAfterPrefix?.query)
    }

    @Test fun extractsYoutubeFilmSearch() {
        val command = VoiceCommandPolicy.parse("YouTube film aç Interstellar")
        assertEquals(VoiceCommandPolicy.Action.OPEN_YOUTUBE_FILM, command?.action)
        assertEquals("Interstellar", command?.query)
        assertEquals(VoiceCommandPolicy.Action.OPEN_YOUTUBE_FILM, VoiceCommandPolicy.parse("YouTube film aç")?.action)
    }

    @Test fun rejectsUnknownAndEmptyNamedCommands() {
        assertNull(VoiceCommandPolicy.parse("bu ne komut"))
        assertNull(VoiceCommandPolicy.parse("Kanal aç"))
    }
}
