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
                // A stable ID is authoritative, but duplicate IDs are still ambiguous.
                // Do not highlight the first duplicate row arbitrarily.
                return entries.singleOrNull {
                    it.url == currentUrl && M3uEntryIdentity.forEntry(it) == currentMediaId
                }
            }
            if (!currentTitle.isNullOrBlank()) {
                entries.singleOrNull { it.url == currentUrl && it.name == currentTitle }
                    ?.let { return it }
            }
            // A URL-only fallback is safe only when it identifies exactly one channel.
            return entries.singleOrNull { it.url == currentUrl }
        }
        if (rememberedUrl.isNullOrBlank()) return null
        if (!rememberedName.isNullOrBlank()) {
            entries.singleOrNull { it.url == rememberedUrl && it.name == rememberedName }
                ?.let { return it }
        }
        // Legacy preferences may lack a title; never highlight an arbitrary duplicate URL.
        return entries.singleOrNull { it.url == rememberedUrl }
    }
}
