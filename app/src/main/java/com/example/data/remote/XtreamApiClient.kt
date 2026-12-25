package com.example.data.remote

import com.example.data.local.ChannelEntity
import com.example.data.local.SeriesEpisodeEntity
import com.example.data.local.VodItemEntity
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class XtreamAccountInfo(
    val status: String,
    val expDate: String,
    val activeConnections: String,
    val maxConnections: String,
)

data class XtreamSyncResult(
    val accountInfo: XtreamAccountInfo,
    val channels: List<ChannelEntity>,
    val vodItems: List<VodItemEntity>,
    val xmltvUrl: String,
)

/**
 * Real Xtream Codes API client (player_api.php) built on OkHttp + org.json
 * to avoid strict schema failures across inconsistent IPTV panel forks.
 */
class XtreamApiClient(private val okHttpClient: OkHttpClient) {
    private val accentPalette = listOf(
        "#00D4FF", "#10B981", "#F5B041", "#8B5CF6", "#EF4444", "#3B82F6", "#EC4899"
    )

    suspend fun fetchFullCatalog(
        playlistId: Long,
        rawServerUrl: String,
        username: String,
        password: String,
        userAgent: String,
    ): Result<XtreamSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            val encUser = URLEncoder.encode(username, "UTF-8")
            val encPass = URLEncoder.encode(password, "UTF-8")
            val apiPrefix = "$baseUrl/player_api.php?username=$encUser&password=$encPass"

            val authJson = JSONObject(executeGet(apiPrefix, userAgent))
            val userInfo = authJson.optJSONObject("user_info")
                ?: error("Invalid Xtream server response")
            val status = userInfo.optString("status", "Active")
            val authOk = userInfo.optInt("auth", 1)
            if (authOk == 0) {
                error("Authentication rejected by provider")
            }

            val accountInfo = XtreamAccountInfo(
                status = status,
                expDate = userInfo.optString("exp_date", ""),
                activeConnections = userInfo.optString("active_cons", "0"),
                maxConnections = userInfo.optString("max_connections", "1"),
            )

            // Fetch category name lookup maps safely
            val liveCatMap = fetchCategoryMap("$apiPrefix&action=get_live_categories", userAgent)
            val vodCatMap = fetchCategoryMap("$apiPrefix&action=get_vod_categories", userAgent)

            // Live channels
            val liveArray = runCatching {
                JSONArray(executeGet("$apiPrefix&action=get_live_streams", userAgent))
            }.getOrDefault(JSONArray())

            val channels = buildList {
                for (i in 0 until liveArray.length()) {
                    val obj = liveArray.optJSONObject(i) ?: continue
                    val streamId = obj.optString("stream_id").ifEmpty { continue }
                    val name = obj.optString("name", "Channel ${i + 1}")
                    val catId = obj.optString("category_id")
                    val group = liveCatMap[catId] ?: "Live TV"
                    val logo = obj.optString("stream_icon", "")
                    val epgId = obj.optString("epg_channel_id", "")
                    val num = obj.optInt("num", i + 1)
                    val tvArchive = obj.optInt("tv_archive", 0) == 1
                    val archiveDays = obj.optInt("tv_archive_duration", 0)
                    add(
                        ChannelEntity(
                            playlistId = playlistId,
                            number = if (num > 0) num else i + 1,
                            name = name,
                            groupTitle = group,
                            logoUrl = logo,
                            streamUrl = "$baseUrl/live/$encUser/$encPass/$streamId.m3u8",
                            epgChannelId = epgId,
                            resolutionBadge = inferBadge(name),
                            hasCatchup = tvArchive,
                            catchupDays = archiveDays,
                            isAdult = obj.optString("is_adult") == "1",
                            accentHex = accentPalette[i % accentPalette.size],
                        )
                    )
                }
            }

            // VOD movies (limit initial sync for responsive TV UX)
            val vodArray = runCatching {
                JSONArray(executeGet("$apiPrefix&action=get_vod_streams", userAgent))
            }.getOrDefault(JSONArray())

            val vodItems = buildList {
                val cap = minOf(vodArray.length(), 400)
                for (i in 0 until cap) {
                    val obj = vodArray.optJSONObject(i) ?: continue
                    val streamId = obj.optString("stream_id").ifEmpty { continue }
                    val title = obj.optString("name", "Movie ${i + 1}")
                    val ext = obj.optString("container_extension", "mp4").ifEmpty { "mp4" }
                    val catId = obj.optString("category_id")
                    val rating = obj.optString("rating", "0").toFloatOrNull() ?: 7.0f
                    add(
                        VodItemEntity(
                            playlistId = playlistId,
                            externalId = streamId,
                            title = title,
                            type = "MOVIE",
                            streamUrl = "$baseUrl/movie/$encUser/$encPass/$streamId.$ext",
                            posterUrl = obj.optString("stream_icon", ""),
                            category = vodCatMap[catId] ?: "Movies",
                            rating = rating.coerceIn(0f, 10f),
                            resolutionBadge = inferBadge(title),
                            artworkKey = "cinema",
                        )
                    )
                }
            }

            XtreamSyncResult(
                accountInfo = accountInfo,
                channels = channels,
                vodItems = vodItems,
                xmltvUrl = "$baseUrl/xmltv.php?username=$encUser&password=$encPass",
            )
        }
    }

    suspend fun fetchSeriesEpisodes(
        rawServerUrl: String,
        username: String,
        password: String,
        seriesId: Long,
        externalSeriesId: String,
        userAgent: String,
    ): Result<List<SeriesEpisodeEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeBaseUrl(rawServerUrl)
            val encUser = URLEncoder.encode(username, "UTF-8")
            val encPass = URLEncoder.encode(password, "UTF-8")
            val url = "$baseUrl/player_api.php?username=$encUser&password=$encPass&action=get_series_info&series_id=$externalSeriesId"
            val root = JSONObject(executeGet(url, userAgent))
            val episodesObj = root.optJSONObject("episodes") ?: return@runCatching emptyList()
            val results = mutableListOf<SeriesEpisodeEntity>()
            val seasonKeys = episodesObj.keys()
            while (seasonKeys.hasNext()) {
                val seasonKey = seasonKeys.next()
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                val arr = episodesObj.optJSONArray(seasonKey) ?: continue
                for (i in 0 until arr.length()) {
                    val ep = arr.optJSONObject(i) ?: continue
                    val id = ep.optString("id").ifEmpty { continue }
                    val ext = ep.optString("container_extension", "mp4").ifEmpty { "mp4" }
                    val info = ep.optJSONObject("info")
                    results.add(
                        SeriesEpisodeEntity(
                            seriesId = seriesId,
                            seasonNumber = seasonNum,
                            episodeNumber = ep.optInt("episode_num", i + 1),
                            title = ep.optString("title", "Episode ${i + 1}"),
                            streamUrl = "$baseUrl/series/$encUser/$encPass/$id.$ext",
                            durationMinutes = (info?.optInt("duration_secs", 2400) ?: 2400) / 60,
                            synopsis = info?.optString("plot", "").orEmpty(),
                        )
                    )
                }
            }
            results.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
        }
    }

    private fun fetchCategoryMap(url: String, userAgent: String): Map<String, String> {
        return runCatching {
            val arr = JSONArray(executeGet(url, userAgent))
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("category_id")
                    val name = obj.optString("category_name")
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        put(id, name)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun executeGet(url: String, userAgent: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent.ifBlank { "SenaStream3/3.0" })
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Server returned HTTP ${response.code}")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    private fun inferBadge(name: String): String {
        val u = name.uppercase()
        return when {
            "4K" in u || "UHD" in u -> "4K"
            "FHD" in u || "1080" in u -> "FHD"
            "HD" in u -> "HD"
            else -> "HD"
        }
    }
}
