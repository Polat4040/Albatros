package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeUrlPolicyTest {
    @Test fun acceptsOfficialYouTubeUrlFormats() {
        assertEquals("abcdefghijk", YouTubeUrlPolicy.videoId("https://www.youtube.com/watch?v=abcdefghijk"))
        assertEquals("abcdefghijk", YouTubeUrlPolicy.videoId("https://youtu.be/abcdefghijk"))
        assertEquals("abcdefghijk", YouTubeUrlPolicy.videoId("https://m.youtube.com/shorts/abcdefghijk"))
        assertEquals("abcdefghijk", YouTubeUrlPolicy.videoId("https://www.youtube-nocookie.com/embed/abcdefghijk"))
    }

    @Test fun rejectsLookalikeAndUntrustedHosts() {
        assertNull(YouTubeUrlPolicy.videoId("https://example.com/watch?v=abcdefghijk"))
        assertNull(YouTubeUrlPolicy.videoId("https://youtube.com.evil.example/watch?v=abcdefghijk"))
        assertNull(YouTubeUrlPolicy.videoId("https://user@youtube.com/watch?v=abcdefghijk"))
    }

    @Test fun rejectsInvalidSchemesPortsAndVideoIds() {
        assertNull(YouTubeUrlPolicy.videoId("javascript://youtube.com/watch?v=abcdefghijk"))
        assertNull(YouTubeUrlPolicy.videoId("https://youtube.com:444/watch?v=abcdefghijk"))
        assertNull(YouTubeUrlPolicy.videoId("https://youtube.com/watch?v=short"))
    }
}
