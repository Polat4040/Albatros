package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationDestinationTest {
    @Test
    fun supportedTravelModesAreIncludedInDirectionsUrl() {
        assertTrue(NavigationDestination.mapsDirectionsUrl("Berlin", "walking")!!.endsWith("&travelmode=walking"))
        assertTrue(NavigationDestination.mapsDirectionsUrl("Berlin", "bicycling")!!.endsWith("&travelmode=bicycling"))
        assertTrue(NavigationDestination.mapsDirectionsUrl("Berlin", "transit")!!.endsWith("&travelmode=transit"))
    }

    @Test
    fun unsupportedTravelModeIsRejected() {
        assertNull(NavigationDestination.mapsDirectionsUrl("Berlin", "flying"))
    }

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
    fun destinationAtMaximumLengthIsAccepted() {
        val url = NavigationDestination.mapsDirectionsUrl("a".repeat(200))

        assertTrue(url!!.contains("destination=" + "a".repeat(200)))
    }

    @Test
    fun queryDelimitersCannotInjectAdditionalParameters() {
        val url = NavigationDestination.mapsDirectionsUrl("A&B?x=1#home")

        assertTrue(url!!.contains("destination=A%26B%3Fx%3D1%23home"))
        assertTrue(url.endsWith("&travelmode=driving"))
    }

    @Test
    fun destinationLongerThanLimitIsRejected() {
        assertNull(NavigationDestination.mapsDirectionsUrl("a".repeat(201)))
    }
}
