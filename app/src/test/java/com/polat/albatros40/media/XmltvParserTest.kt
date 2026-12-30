package com.polat.albatros40.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XmltvParserTest {
    @Test
    fun parsesProgrammeTimesAndMetadata() {
        val programmes = XmltvParser.parse(
            """<?xml version="1.0" encoding="UTF-8"?>
                <tv>
                  <channel id="news"><display-name>News</display-name></channel>
                  <programme start="20261230130000 +0100" stop="20261230140000 +0100" channel="news">
                    <title lang="tr">Ana Haber</title>
                    <desc>Günün gelişmeleri</desc>
                  </programme>
                </tv>"""
        )

        assertEquals(1, programmes.size)
        assertEquals("news", programmes[0].channelId)
        assertEquals("Ana Haber", programmes[0].title)
        assertEquals("Günün gelişmeleri", programmes[0].description)
        assertEquals(60 * 60 * 1000L, programmes[0].endTimeMillis - programmes[0].startTimeMillis)
    }

    @Test
    fun skipsInvalidProgrammeRecords() {
        val programmes = XmltvParser.parse(
            """<tv>
                <programme start="bad" stop="bad" channel="x"><title>Bad</title></programme>
                <programme start="20261230130000 +0000" stop="20261230120000 +0000" channel="x"><title>Backwards</title></programme>
                <programme start="20261230130000 +0000" stop="20261230140000 +0000" channel="x"><title> </title></programme>
            </tv>"""
        )
        assertTrue(programmes.isEmpty())
    }

    @Test
    fun rejectsTrailingGarbageInProgrammeTimestamps() {
        val programmes = XmltvParser.parse(
            """<tv>
                <programme start="20261230130000 +0000garbage" stop="20261230140000 +0000" channel="x">
                    <title>Invalid start</title>
                </programme>
                <programme start="20261230130000 +0000" stop="20261230140000 +0000junk" channel="x">
                    <title>Invalid stop</title>
                </programme>
            </tv>"""
        )
        assertTrue(programmes.isEmpty())
    }

    @Test
    fun sortsProgrammesByChannelAndStartTime() {
        val programmes = XmltvParser.parse(
            """<tv>
                <programme start="20261230140000 +0000" stop="20261230150000 +0000" channel="b"><title>B</title></programme>
                <programme start="20261230120000 +0000" stop="20261230130000 +0000" channel="a"><title>A2</title></programme>
                <programme start="20261230110000 +0000" stop="20261230120000 +0000" channel="a"><title>A1</title></programme>
            </tv>"""
        )
        assertEquals(listOf("A1", "A2", "B"), programmes.map { it.title })
    }

    @Test
    fun rejectsDoctypeAndExternalEntityPayloads() {
        val programmes = XmltvParser.parse(
            """<!DOCTYPE tv [<!ENTITY x SYSTEM "file:///etc/passwd">]>
                <tv><programme start="20261230130000 +0000" stop="20261230140000 +0000" channel="x">
                <title>&x;</title></programme></tv>"""
        )
        assertTrue(programmes.isEmpty())
    }
}
