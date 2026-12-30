package com.polat.albatros40

import com.polat.albatros40.media.M3uEntry

/** Keeps a saved category filter only while that category exists in the loaded playlist. */
internal object CategoryFilterSelection {
    fun reconcile(selectedCategory: String?, entries: List<M3uEntry>): String? {
        if (selectedCategory.isNullOrBlank()) return null
        return entries.asSequence()
            .map { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }
            .firstOrNull { it.equals(selectedCategory, ignoreCase = true) }
    }
}
