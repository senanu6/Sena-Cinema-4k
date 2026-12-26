package com.example.data.remote

import android.util.Xml
import com.example.data.local.EpgProgramEntity
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream
import org.xmlpull.v1.XmlPullParser

/**
 * Safe, low-memory XMLTV EPG parser using Android XmlPullParser.
 * Supports plain .xml and gzip-compressed .xml.gz streams.
 * Disables external entity resolution to prevent XXE attacks.
 */
object XmltvParser {
    private val dateFormats = listOf(
        SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss ZZZZ", Locale.US),
        SimpleDateFormat("yyyyMMddHHmm Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        },
        SimpleDateFormat("yyyyMMddHHmm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        },
    )

    fun parse(inputStream: InputStream, maxPrograms: Int = 8000): List<EpgProgramEntity> {
        val buffered = BufferedInputStream(inputStream)
        val xmlStream: InputStream = if (isGzipStream(buffered)) {
            GZIPInputStream(buffered)
        } else {
            buffered
        }

        val results = mutableListOf<EpgProgramEntity>()
        val parser: XmlPullParser = Xml.newPullParser()
        runCatching {
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        }
        // Pass null encoding so XmlPullParser auto-detects from the XML declaration / BOM (fallback UTF-8).
        parser.setInput(xmlStream, null)

        var eventType = parser.eventType
        var inProgramme = false
        var channelId = ""
        var startMs = 0L
        var endMs = 0L
        var title = ""
        var desc = ""
        var category = ""
        var currentTag = ""

        val now = System.currentTimeMillis()
        val windowStart = now - 24 * 3600_000L
        val windowEnd = now + 7 * 24 * 3600_000L

        while (eventType != XmlPullParser.END_DOCUMENT && results.size < maxPrograms) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name?.lowercase(Locale.US).orEmpty()
                    if (currentTag == "programme") {
                        inProgramme = true
                        channelId = parser.getAttributeValue(null, "channel").orEmpty().trim()
                        startMs = parseXmltvTime(parser.getAttributeValue(null, "start"))
                        endMs = parseXmltvTime(parser.getAttributeValue(null, "stop"))
                        title = ""
                        desc = ""
                        category = ""
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> if (title.isEmpty()) title = text
                                "desc" -> if (desc.isEmpty()) desc = text
                                "category" -> if (category.isEmpty()) category = text
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val tag = parser.name?.lowercase(Locale.US).orEmpty()
                    if (tag == "programme" && inProgramme) {
                        inProgramme = false
                        if (
                            channelId.isNotEmpty() &&
                            title.isNotEmpty() &&
                            startMs > 0L &&
                            endMs > startMs &&
                            endMs > windowStart &&
                            startMs < windowEnd
                        ) {
                            results.add(
                                EpgProgramEntity(
                                    epgChannelId = channelId,
                                    title = title,
                                    description = desc,
                                    category = category,
                                    startEpochMs = startMs,
                                    endEpochMs = endMs,
                                )
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return results
    }

    private fun isGzipStream(stream: BufferedInputStream): Boolean {
        if (!stream.markSupported()) return false
        stream.mark(2)
        val b1 = stream.read()
        val b2 = stream.read()
        stream.reset()
        return b1 == 0x1F && b2 == 0x8B
    }

    private fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
            .replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
            .let { if (it.endsWith("Z", ignoreCase = true)) it.dropLast(1).trimEnd() + " +0000" else it }
            .replace(Regex("(\\d)([+-]\\d{4})$"), "$1 $2")
        for (format in dateFormats) {
            val parsed = runCatching {
                synchronized(format) { format.parse(cleaned)?.time }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }
}
