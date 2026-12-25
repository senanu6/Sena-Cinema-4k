package com.example.data.remote

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.SeriesEpisodeEntity
import com.example.data.local.VodItemEntity

/**
 * Curated free, legal, open-source HLS/MP4 broadcast test streams so SenaStream3 plays real
 * adaptive video immediately out of the box. Clearly labeled as "Public Demo Streams".
 */
object PublicDemoCatalog {
    const val PLAYLIST_NAME = "Public Demo Streams"

    // Real, legal, publicly available adaptive HLS & MP4 streams
    private const val STREAM_MUX_BBB = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    private const val STREAM_APPLE_FMP4 =
        "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
    private const val STREAM_APPLE_16X9 =
        "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_16x9/bipbop_16x9_variant.m3u8"
    private const val STREAM_TOS_HLS =
        "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"
    private const val STREAM_SINTEL_HLS =
        "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8"
    private const val STREAM_MP4_BBB =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    private const val STREAM_MP4_TOS =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
    private const val STREAM_MP4_SINTEL =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
    private const val STREAM_MP4_ELEPHANTS =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"
    private const val STREAM_MP4_BLAZES =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    private const val STREAM_MP4_ESCAPES =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"
    private const val STREAM_MP4_FUN =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4"
    private const val STREAM_MP4_JOYRIDES =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4"
    private const val STREAM_MP4_OUTBACK =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4"
    private const val STREAM_MP4_BULLRUN =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4"

    fun buildChannels(playlistId: Long): List<ChannelEntity> = listOf(
        ChannelEntity(
            playlistId = playlistId, number = 101, name = "Sena Cinema 4K",
            groupTitle = "Movies", streamUrl = STREAM_TOS_HLS, epgChannelId = "sena_cinema",
            resolutionBadge = "4K", hasCatchup = true, catchupDays = 7, isFavorite = true,
            accentHex = "#F5B041",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 102, name = "Orbital Earth Live",
            groupTitle = "Documentary", streamUrl = STREAM_APPLE_FMP4, epgChannelId = "orbital_earth",
            resolutionBadge = "4K", hasCatchup = true, catchupDays = 3, isFavorite = true,
            accentHex = "#00D4FF",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 103, name = "Arena Sports HDR",
            groupTitle = "Sports", streamUrl = STREAM_MUX_BBB, epgChannelId = "arena_sports",
            resolutionBadge = "FHD", hasCatchup = true, catchupDays = 7, isFavorite = true,
            accentHex = "#10B981",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 104, name = "World Pulse News",
            groupTitle = "News", streamUrl = STREAM_APPLE_16X9, epgChannelId = "world_pulse",
            resolutionBadge = "FHD", hasCatchup = true, catchupDays = 2, isFavorite = false,
            accentHex = "#EF4444",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 105, name = "Animation Prime",
            groupTitle = "Movies", streamUrl = STREAM_SINTEL_HLS, epgChannelId = "animation_prime",
            resolutionBadge = "4K", hasCatchup = true, catchupDays = 5, isFavorite = true,
            accentHex = "#8B5CF6",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 201, name = "Summit Trails TV",
            groupTitle = "Documentary", streamUrl = STREAM_MP4_OUTBACK, epgChannelId = "summit_trails",
            resolutionBadge = "FHD", hasCatchup = false, isFavorite = false,
            accentHex = "#10B981",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 202, name = "Velocity Motorsport",
            groupTitle = "Sports", streamUrl = STREAM_MP4_BULLRUN, epgChannelId = "velocity_motor",
            resolutionBadge = "FHD", hasCatchup = true, catchupDays = 3, isFavorite = false,
            accentHex = "#F5B041",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 301, name = "Studio Showcase",
            groupTitle = "Entertainment", streamUrl = STREAM_MP4_FUN, epgChannelId = "studio_show",
            resolutionBadge = "HD", hasCatchup = false, isFavorite = false,
            accentHex = "#00D4FF",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 302, name = "Horizon Escapes",
            groupTitle = "Documentary", streamUrl = STREAM_MP4_ESCAPES, epgChannelId = "horizon_escapes",
            resolutionBadge = "FHD", hasCatchup = true, catchupDays = 7, isFavorite = false,
            accentHex = "#00D4FF",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 401, name = "ToonStream Kids",
            groupTitle = "Kids", streamUrl = STREAM_MP4_BBB, epgChannelId = "toonstream_kids",
            resolutionBadge = "HD", hasCatchup = true, catchupDays = 3, isFavorite = false,
            accentHex = "#EC4899",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 501, name = "Pulse Soundstage",
            groupTitle = "Music", streamUrl = STREAM_MP4_BLAZES, epgChannelId = "pulse_music",
            resolutionBadge = "HD", hasCatchup = false, isFavorite = false,
            accentHex = "#8B5CF6",
        ),
        ChannelEntity(
            playlistId = playlistId, number = 601, name = "Indie Vault",
            groupTitle = "Movies", streamUrl = STREAM_MP4_ELEPHANTS, epgChannelId = "indie_vault",
            resolutionBadge = "FHD", hasCatchup = false, isFavorite = false,
            accentHex = "#F5B041",
        ),
    )

    fun buildEpgPrograms(nowMs: Long): List<EpgProgramEntity> {
        // Align start to the nearest past 30-minute boundary for crisp grid alignment
        val halfHour = 30 * 60_000L
        val base = (nowMs / halfHour) * halfHour - (60 * 60_000L)

        fun block(
            epgId: String,
            slotOffsetsMins: List<Triple<Int, Int, String>>,
            category: String,
            desc: String,
        ): List<EpgProgramEntity> {
            return slotOffsetsMins.map { (startMin, durMin, title) ->
                EpgProgramEntity(
                    epgChannelId = epgId,
                    title = title,
                    description = desc,
                    category = category,
                    startEpochMs = base + startMin * 60_000L,
                    endEpochMs = base + (startMin + durMin) * 60_000L,
                    isLiveEvent = category == "Sports",
                )
            }
        }

        return buildList {
            addAll(
                block(
                    "sena_cinema",
                    listOf(
                        Triple(0, 90, "Tears of Steel (4K Remaster)"),
                        Triple(90, 90, "Night Circuit: Neo-Tokyo"),
                        Triple(180, 60, "Directors Cut: Sci-Fi Frames"),
                        Triple(240, 120, "Midnight Anthology"),
                    ),
                    "Cinema",
                    "Curated open-cinema showcase mastered in adaptive 4K HDR with multi-track surround sound.",
                )
            )
            addAll(
                block(
                    "orbital_earth",
                    listOf(
                        Triple(0, 60, "Aurora Over the Arctic Limb"),
                        Triple(60, 90, "Low Earth Orbit: Live Telemetry"),
                        Triple(150, 60, "Night Lights Across Continents"),
                        Triple(210, 90, "Deep Ocean Currents"),
                    ),
                    "Documentary",
                    "High-definition orbital observation and science storytelling with live atmospheric feeds.",
                )
            )
            addAll(
                block(
                    "arena_sports",
                    listOf(
                        Triple(0, 60, "Pre-Match Tactical Studio"),
                        Triple(60, 120, "Champions Exhibition Live"),
                        Triple(180, 60, "Post-Game Press Analysis"),
                        Triple(240, 90, "Classic Finals Replay"),
                    ),
                    "Sports",
                    "Low-latency adaptive sports coverage with multi-angle studio commentary and instant catch-up.",
                )
            )
            addAll(
                block(
                    "world_pulse",
                    listOf(
                        Triple(0, 60, "Global Briefing Live"),
                        Triple(60, 60, "Markets & Tech Desk"),
                        Triple(120, 60, "Climate & Energy Report"),
                        Triple(180, 60, "Evening World Headlines"),
                        Triple(240, 60, "Special Correspondents"),
                    ),
                    "News",
                    "Round-the-clock international journalism, economic analysis, and live breaking updates.",
                )
            )
            addAll(
                block(
                    "animation_prime",
                    listOf(
                        Triple(0, 60, "Sintel: Director Commentary"),
                        Triple(60, 90, "Blender Open Movie Marathon"),
                        Triple(150, 60, "Concept Art to Final Render"),
                        Triple(210, 90, "Future Shorts Showcase"),
                    ),
                    "Animation",
                    "Award-winning independent CGI and animated cinema featuring multi-language audio tracks.",
                )
            )
            addAll(
                block(
                    "summit_trails",
                    listOf(
                        Triple(0, 90, "Alpine Ridge Expedition"),
                        Triple(90, 60, "Backcountry Overland"),
                        Triple(150, 90, "Canyon Dusk to Dawn"),
                        Triple(240, 60, "Wilderness Campcraft"),
                    ),
                    "Adventure",
                    "Raw 60fps outdoor journeys across rugged mountain passes and remote coastal trails.",
                )
            )
            addAll(
                block(
                    "velocity_motor",
                    listOf(
                        Triple(0, 60, "Endurance Rally Warmup"),
                        Triple(60, 90, "Continental Rally Live"),
                        Triple(150, 60, "Garage Telemetry Lab"),
                        Triple(210, 90, "Track Day Legends"),
                    ),
                    "Sports",
                    "Motorsport engineering, rally highlights, and cockpit telemetry broadcasts.",
                )
            )
            addAll(
                block(
                    "studio_show",
                    listOf(
                        Triple(0, 60, "Late Evening Variety"),
                        Triple(60, 60, "Creator Roundtable"),
                        Triple(120, 60, "Soundstage Unplugged"),
                        Triple(180, 90, "Weekend Festival Preview"),
                    ),
                    "Entertainment",
                    "Studio talk shows, live comedy sets, and behind-the-scenes entertainment specials.",
                )
            )
            addAll(
                block(
                    "horizon_escapes",
                    listOf(
                        Triple(0, 60, "Fjords in Winter Light"),
                        Triple(60, 60, "Island Hopping 4K"),
                        Triple(120, 90, "Slow TV: Coastal Rail"),
                        Triple(210, 90, "Architectural Wonders"),
                    ),
                    "Travel",
                    "Uninterrupted scenic travelogues and ambient slow television designed for big screens.",
                )
            )
            addAll(
                block(
                    "toonstream_kids",
                    listOf(
                        Triple(0, 60, "Big Buck Bunny Classics"),
                        Triple(60, 60, "Forest Friends Stories"),
                        Triple(120, 60, "Space Explorer Cadets"),
                        Triple(180, 60, "Bedtime Tales"),
                    ),
                    "Kids",
                    "Family-friendly animated shorts and playful adventure stories with zero ads.",
                )
            )
            addAll(
                block(
                    "pulse_music",
                    listOf(
                        Triple(0, 60, "Electronic Horizons Live"),
                        Triple(60, 60, "Ambient Lo-Fi Session"),
                        Triple(120, 60, "Synthwave Midnight Set"),
                        Triple(180, 90, "Acoustic Rooftop Series"),
                    ),
                    "Music",
                    "High-bitrate audio-forward music visuals and uninterrupted festival stage sets.",
                )
            )
            addAll(
                block(
                    "indie_vault",
                    listOf(
                        Triple(0, 90, "Elephants Dream (Restored)"),
                        Triple(90, 90, "Experimental Cinema Vol. 3"),
                        Triple(180, 60, "Sound Design Masters"),
                        Triple(240, 90, "Festival Jury Picks"),
                    ),
                    "Cinema",
                    "Restored independent short films and experimental visual storytelling.",
                )
            )
        }
    }

    fun buildVodItems(playlistId: Long): List<VodItemEntity> = listOf(
        VodItemEntity(
            playlistId = playlistId, externalId = "tos_4k", title = "Tears of Steel",
            type = "MOVIE", streamUrl = STREAM_MP4_TOS, category = "Sci-Fi",
            year = 2024, rating = 8.6f, durationMinutes = 12,
            synopsis = "In a rain-drenched future Amsterdam, a band of resistance fighters attempts to reverse the memory-scarring events that turned humanity against machines.",
            director = "Ian Hubert", cast = "Derek de Lint, Sergio Hasselbaink, Rogier Schippers",
            resolutionBadge = "4K", isFavorite = true, artworkKey = "cinema",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "sintel_4k", title = "Sintel",
            type = "MOVIE", streamUrl = STREAM_MP4_SINTEL, category = "Fantasy",
            year = 2023, rating = 8.9f, durationMinutes = 15,
            synopsis = "A solitary wanderer crosses frozen ridges and ancient citadels searching for a lost dragon companion she once nursed back to health.",
            director = "Colin Levy", cast = "Halina Reijn, Thom Hoffman",
            resolutionBadge = "4K", isFavorite = true, artworkKey = "hero",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "bbb_hdr", title = "Big Buck Bunny",
            type = "MOVIE", streamUrl = STREAM_MP4_BBB, category = "Animation",
            year = 2023, rating = 8.1f, durationMinutes = 10,
            synopsis = "A gentle woodland giant decides enough is enough when a trio of mischievous rodents disrupts the calm of a sunlit meadow.",
            director = "Sacha Goedegebure", cast = "Blender Open Movie Ensemble",
            resolutionBadge = "FHD", artworkKey = "nature",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "elephants_dream", title = "Elephants Dream",
            type = "MOVIE", streamUrl = STREAM_MP4_ELEPHANTS, category = "Sci-Fi",
            year = 2022, rating = 7.7f, durationMinutes = 11,
            synopsis = "Two travelers wander through an endless surreal machine architecture, debating whether the structure serves humanity or traps it.",
            director = "Bassam Kurdali", cast = "Tygo Gernandt, Cas Jansen",
            resolutionBadge = "FHD", artworkKey = "cinema",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "overland_doc", title = "Nordic Light & Stone",
            type = "MOVIE", streamUrl = STREAM_MP4_ESCAPES, category = "Documentary",
            year = 2025, rating = 9.1f, durationMinutes = 52,
            synopsis = "Captured across four arctic winters, an intimate portrait of coastal fjords illuminated by solar storms and geomagnetic auroras.",
            director = "Maren Solberg", cast = "Narrated by Jonas Lind",
            resolutionBadge = "4K", isFavorite = true, artworkKey = "nature",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "rally_doc", title = "Midnight Asphalt",
            type = "MOVIE", streamUrl = STREAM_MP4_BULLRUN, category = "Action",
            year = 2024, rating = 8.3f, durationMinutes = 48,
            synopsis = "Behind the scenes with endurance drivers pushing prototype chassis across deserted mountain highways after sunset.",
            director = "Devon Brooks", cast = "Elena Ruiz, Malik Mensah",
            resolutionBadge = "FHD", artworkKey = "cinema",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "series_orbital", title = "Orbital Horizons",
            type = "SERIES", streamUrl = STREAM_APPLE_FMP4, category = "Documentary",
            year = 2025, rating = 9.2f, durationMinutes = 45,
            synopsis = "An ultra-HD docuseries exploring low Earth orbit telemetry, climate phenomena, and the engineers keeping live global networks aloft.",
            director = "Sena Originals", cast = "Dr. Amara Osei, Kenji Takahashi",
            resolutionBadge = "4K", isFavorite = true, artworkKey = "hero",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "series_signal", title = "Signal Zero",
            type = "SERIES", streamUrl = STREAM_TOS_HLS, category = "Sci-Fi",
            year = 2025, rating = 8.8f, durationMinutes = 42,
            synopsis = "When a pirate broadcast interrupts every satellite dish over the Atlantic, a telecom analyst races to trace the source before midnight.",
            director = "Nora Mensah", cast = "Theo Grant, Priya Nair, Lucas Meyer",
            resolutionBadge = "4K", artworkKey = "cinema",
        ),
        VodItemEntity(
            playlistId = playlistId, externalId = "series_wild", title = "Arctic Pulse",
            type = "SERIES", streamUrl = STREAM_MP4_OUTBACK, category = "Documentary",
            year = 2024, rating = 8.7f, durationMinutes = 38,
            synopsis = "Follow polar meteorologists and wildlife cinematographers documenting the quietest frontier on Earth.",
            director = "Henrik Lind", cast = "Soren Bakke, Linnea Holm",
            resolutionBadge = "4K", artworkKey = "nature",
        ),
    )

    fun buildEpisodesForSeries(seriesItems: List<VodItemEntity>): List<SeriesEpisodeEntity> {
        val result = mutableListOf<SeriesEpisodeEntity>()
        seriesItems.filter { it.type == "SERIES" }.forEach { series ->
            when (series.externalId) {
                "series_orbital" -> {
                    result.addAll(
                        listOf(
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 1, title = "First Light Over the Limb", streamUrl = STREAM_APPLE_FMP4, durationMinutes = 44, synopsis = "A dawn orbit traces the glowing edge of the upper atmosphere.", watchedPositionMs = 45_000L, durationMs = 240_000L),
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 2, title = "Aurora Corridors", streamUrl = STREAM_MP4_ESCAPES, durationMinutes = 46, synopsis = "Charged solar particles ignite emerald curtains over northern seas."),
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 3, title = "City Grids at 03:00", streamUrl = STREAM_MP4_FUN, durationMinutes = 42, synopsis = "Mapping human energy footprints from 400 kilometers above."),
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 2, episodeNumber = 1, title = "Storm Eye Telemetry", streamUrl = STREAM_APPLE_16X9, durationMinutes = 48, synopsis = "Dual-band satellite relays track supercell formation in real time."),
                        )
                    )
                }
                "series_signal" -> {
                    result.addAll(
                        listOf(
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 1, title = "Carrier Wave", streamUrl = STREAM_TOS_HLS, durationMinutes = 42, synopsis = "An encrypted burst locks onto transponder 7B during live news."),
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 2, title = "Dead Channel", streamUrl = STREAM_MP4_TOS, durationMinutes = 41, synopsis = "Trace logs lead deep beneath a decommissioned coastal station."),
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 3, title = "Glass Horizon", streamUrl = STREAM_MP4_ELEPHANTS, durationMinutes = 45, synopsis = "The broadcast source reveals an unexpected architect."),
                        )
                    )
                }
                else -> {
                    result.addAll(
                        listOf(
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 1, title = "Twilight Fjord", streamUrl = STREAM_MP4_OUTBACK, durationMinutes = 38, synopsis = "Setting up long-exposure rigs before polar night descends."),
                            SeriesEpisodeEntity(seriesId = series.id, seasonNumber = 1, episodeNumber = 2, title = "Glacier Acoustic", streamUrl = STREAM_MP4_JOYRIDES, durationMinutes = 40, synopsis = "Hydrophones capture the low resonance of shifting ice sheets."),
                        )
                    )
                }
            }
        }
        return result
    }
}
