package com.polat.albatros40.media

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/** A single XMLTV programme, represented with UTC epoch milliseconds. */
data class XmltvProgramme(
    val channelId: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val title: String,
    val description: String?
)

/**
 * Parses XMLTV programme data without performing network requests.
 * DTDs and external entities are disabled to prevent XXE and local-file access.
 */
object XmltvParser {
    private const val MAX_XML_BYTES = 8 * 1024 * 1024

    fun parse(xml: String): List<XmltvProgramme> {
        if (xml.isBlank() || xml.toByteArray(Charsets.UTF_8).size > MAX_XML_BYTES) return emptyList()
        return try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setXIncludeAware(false)
                isExpandEntityReferences = false
            }
            val document = factory.newDocumentBuilder().parse(
                ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8))
            )
            val nodes = document.getElementsByTagName("programme")
            buildList {
                for (index in 0 until nodes.length) {
                    val element = nodes.item(index) as? Element ?: continue
                    val channel = element.getAttribute("channel").trim()
                    val start = parseXmltvTime(element.getAttribute("start")) ?: continue
                    val end = parseXmltvTime(element.getAttribute("stop")) ?: continue
                    if (channel.isEmpty() || end <= start) continue
                    val title = firstText(element, "title").orEmpty()
                    if (title.isBlank()) continue
                    add(
                        XmltvProgramme(
                            channelId = channel,
                            startTimeMillis = start,
                            endTimeMillis = end,
                            title = title,
                            description = firstText(element, "desc")?.takeIf(String::isNotBlank)
                        )
                    )
                }
            }.sortedWith(compareBy<XmltvProgramme> { it.channelId }.thenBy { it.startTimeMillis })
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun firstText(element: Element, tag: String): String? =
        (element.getElementsByTagName(tag).item(0) as? Element)
            ?.textContent
            ?.trim()

    private fun parseXmltvTime(value: String): Long? {
        val normalized = value.trim().replace(Regex("""\s+"""), " ")
        val formats = listOf("yyyyMMddHHmmss Z", "yyyyMMddHHmm Z")
        for (pattern in formats) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.ROOT).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val position = ParsePosition(0)
                val parsed = parser.parse(normalized, position)
                // Reject trailing junk and partially parsed timestamps.
                if (parsed != null && position.errorIndex < 0 && position.index == normalized.length) {
                    return parsed.time
                }
            } catch (_: Exception) {
                // Try the next supported XMLTV timestamp form.
            }
        }
        return null
    }
}
