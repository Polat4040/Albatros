package com.polat.albatros40.media

/** Keeps the phone's selected row aligned with the live player after a playlist refresh. */
internal object PlaylistRefreshSelection {
    fun resolve(
        entries: List<M3uEntry>,
        currentUrl: String?,
        currentTitle: String?,
        rememberedUrl: String?,
        rememberedName: String?
    ): M3uEntry? {
        if (!currentUrl.isNullOrBlank()) {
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
