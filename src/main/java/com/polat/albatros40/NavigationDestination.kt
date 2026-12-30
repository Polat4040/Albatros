package com.polat.albatros40

import java.net.URLEncoder

/**
 * Builds a Google Maps directions URL without requesting or tracking device location.
 * The Maps app/browser handles route calculation after the user explicitly taps the button.
 */
object NavigationDestination {
    private const val MAX_DESTINATION_LENGTH = 200

    fun mapsDirectionsUrl(destination: String): String? {
        val normalized = destination.trim()
        if (normalized.isEmpty() ||
            normalized.length > MAX_DESTINATION_LENGTH ||
            normalized.any { Character.isISOControl(it) }
        ) {
            return null
        }

        val encodedDestination = URLEncoder.encode(normalized, "UTF-8")
        return "https://www.google.com/maps/dir/?api=1&destination=$encodedDestination&travelmode=driving"
    }
}
