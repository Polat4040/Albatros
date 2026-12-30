package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationDestinationTest {
    @Test
    fun blankDestinationIsRejected() {
        assertNull(NavigationDestination.mapsDirectionsUrl("   "))
    }

    @Test
    fun destinationIsTrimmedAndUrlEncoded() {
        val url = NavigationDestination.mapsDirectionsUrl("  Ludwigshafen am Rhein  ")

        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=Ludwigshafen+am+Rhein&travelmode=driving",
            url
        )
    }

    @Test
    fun unicodeAndPunctuationAreEncoded() {
        val url = NavigationDestination.mapsDirectionsUrl("Münster, Straße 5")

        assertTrue(url!!.contains("destination=M%C3%BCnster%2C+Stra%C3%9Fe+5"))
    }

    @Test
    fun controlCharactersAreRejected() {
        assertNull(NavigationDestination.mapsDirectionsUrl("Main Street\nBerlin"))
    }

    @Test
    fun destinationLongerThanLimitIsRejected() {
        assertNull(NavigationDestination.mapsDirectionsUrl("a".repeat(201)))
    }
}
