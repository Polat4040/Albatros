package com.polat.albatros40

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OemCompatibilityTest {
    @Test fun xiaomiRedmiAndPocoUseXiaomiGuidance() {
        listOf("Xiaomi 14", "Redmi Note", "POCO F6").forEach { model ->
            val guidance = OemCompatibility.guidanceFor(model)
            assertTrue(guidance.title.startsWith("Xiaomi"))
            assertEquals(3, guidance.steps.size)
        }
    }

    @Test fun samsungUsesOneUiGuidance() {
        val guidance = OemCompatibility.guidanceFor("samsung SM-S928B")
        assertTrue(guidance.title.contains("Samsung"))
        assertTrue(guidance.steps.any { it.contains("Asla uyumayan") })
    }

    @Test fun huaweiAndHonorUseTheirOwnGuidance() {
        listOf("HUAWEI Pura", "HONOR Magic").forEach { model ->
            assertTrue(OemCompatibility.guidanceFor(model).title.contains("Huawei"))
        }
    }

    @Test fun unknownManufacturersGetGenericAndroidGuidance() {
        assertEquals("Android arka plan oynatma ayarları", OemCompatibility.guidanceFor("Google Pixel").title)
    }
}
