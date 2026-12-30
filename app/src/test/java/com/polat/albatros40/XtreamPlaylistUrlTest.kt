package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class XtreamPlaylistUrlTest {
    @Test fun buildsStandardM3uPlusEndpoint() {
        assertEquals("https://iptv.example:8080/get.php?username=user&password=pass&type=m3u_plus&output=ts",
            XtreamPlaylistUrl.build("https://iptv.example:8080/", "user", "pass"))
    }

    @Test fun encodesCredentials() {
        assertEquals("https://iptv.example/get.php?username=user%40mail.com&password=p%26ss%3Dword&type=m3u_plus&output=ts",
            XtreamPlaylistUrl.build("https://iptv.example", "user@mail.com", "p&ss=word"))
    }

    @Test fun rejectsUnsafeOrIncompleteServerDetails() {
        assertNull(XtreamPlaylistUrl.build("ftp://iptv.example", "u", "p"))
        assertNull(XtreamPlaylistUrl.build("https://u:p@iptv.example", "u", "p"))
        assertNull(XtreamPlaylistUrl.build("https://iptv.example/path", "u", "p"))
        assertNull(XtreamPlaylistUrl.build("https://iptv.example", "", "p"))
        assertNull(XtreamPlaylistUrl.build("https://iptv.example", "u", ""))
    }

    @Test fun acceptsUppercaseHttpsSchemeUnderTurkishDefaultLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals(
                "HTTPS://iptv.example/get.php?username=u&password=p&type=m3u_plus&output=ts",
                XtreamPlaylistUrl.build("HTTPS://iptv.example", "u", "p")
            )
        } finally {
            Locale.setDefault(previous)
        }
    }
}
