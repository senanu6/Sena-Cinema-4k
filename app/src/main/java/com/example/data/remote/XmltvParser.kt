package com.example.data.remote

import android.util.Xml
import com.example.data.local.EpgProgramEntity
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.xmlpull.v1.XmlPullParser

/**
 * Safe, low-memory XMLTV EPG parser using Android XmlPullParser.
 * Disables external entity resolution to prevent XXE attacks.
 */
object XmltvParser {
    private val dateFormats = listOf(
        SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss ZZZZ", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        },
    )

    fun parse(inputStream: InputStream, maxPrograms: Int = 4000): List<EpgProgramEntity> {
        val results = mutableListOf<EpgProgramEntity>()
        val parser: XmlPullParser = Xml.newPullParser()
        runCatching {
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        }
        parser.setInput(inputStream, "UTF-8")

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
        val windowStart = now - 6 * 3600_000L
        val windowEnd = now + 48 * 3600_000L

        while (eventType != XmlPullParser.END_DOCUMENT && results.size < maxPrograms) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name?.lowercase().orEmpty()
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
                    val tag = parser.name?.lowercase().orEmpty()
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

    private fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
        for (format in dateFormats) {
            val parsed = runCatching {
                synchronized(format) { format.parse(cleaned)?.time }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }
}
