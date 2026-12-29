package com.polat.albatros40.media

/** Keeps the phone's selected row aligned with the live player after a playlist refresh. */
internal object PlaylistRefreshSelection {
    fun resolve(
        entries: List<M3uEntry>,
        currentUrl: String?,
        currentTitle: String?,
        rememberedUrl: String?,
        rememberedName: String?,
        currentMediaId: String? = null
    ): M3uEntry? {
        if (!currentUrl.isNullOrBlank()) {
            if (!currentMediaId.isNullOrBlank()) {
                // A stable player ID distinguishes entries that share both URL and title.
                // Treat it as authoritative rather than highlighting a different channel.
                return entries.firstOrNull {
                    it.url == currentUrl && M3uEntryIdentity.forEntry(it) == currentMediaId
                }
            }
            return entries.firstOrNull {
                it.url == currentUrl && !currentTitle.isNullOrBlank() && it.name == currentTitle
            } ?: entries.firstOrNull { it.url == currentUrl }
        }
        if (rememberedUrl.isNullOrBlank()) return null
        return entries.firstOrNull {
            it.url == rememberedUrl && !rememberedName.isNullOrBlank() && it.name == rememberedName
        } ?: entries.firstOrNull { it.url == rememberedUrl }
    }
}
