package org.simpmusic.lyrics

import com.maxrave.ktorext.crypto.Hmac
import com.maxrave.ktorext.crypto.HmacUri
import com.maxrave.logger.Logger
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import org.simpmusic.lyrics.am.AMAlbumResource
import org.simpmusic.lyrics.am.AMSongWithAlbum
import org.simpmusic.lyrics.am.parseAMHlsVariants
import org.simpmusic.lyrics.am.pickAMRendition
import org.simpmusic.lyrics.am.AMArtistResource
import org.simpmusic.lyrics.am.AMSearchResponse
import org.simpmusic.lyrics.domain.Lyrics
import org.simpmusic.lyrics.models.request.LyricsBody
import org.simpmusic.lyrics.models.request.TranslatedLyricsBody
import org.simpmusic.lyrics.models.response.BaseResponse
import org.simpmusic.lyrics.models.response.BetterLyricsResponse
import org.simpmusic.lyrics.models.response.BetterLyricsProviderResponse
import org.simpmusic.lyrics.models.response.LrclibObject
import org.simpmusic.lyrics.models.response.LyricsResponse
import org.simpmusic.lyrics.models.response.TranslatedLyricsResponse
import org.simpmusic.lyrics.parser.parseSyncedLyrics
import org.simpmusic.lyrics.parser.parseUnsyncedLyrics
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.math.abs

private const val TAG = "SimpMusicLyricsClient"

class SimpMusicLyricsClient {
    private val algorithm = ""

    private val hmacService = Hmac("HmacSHA256", "simpmusic-lyrics")
    private val lyricsService = SimpMusicLyrics()
    private var insertingLyrics: Pair<String?, Boolean> = (null to false)
    private val isInsertingLyrics: Boolean
        get() = insertingLyrics.second

    private var tooManyRequest: Boolean = false

    private var insertingTranslatedLyrics: Pair<String?, Boolean> = (null to false)
    private val isInsertingTranslatedLyrics: Boolean
        get() = insertingTranslatedLyrics.second

    suspend fun getLyrics(videoId: String): Result<List<LyricsResponse>> =
        runCatching {
            lyricsService.findLyricsByVideoId(videoId).bodyOrThrow<List<LyricsResponse>>()
        }

    suspend fun getTranslatedLyrics(
        videoId: String,
        language: String,
    ): Result<TranslatedLyricsResponse> =
        runCatching {
            if (language.length != 2) {
                throw IllegalArgumentException("Language code must be a 2-letter code")
            }
            lyricsService.findTranslatedLyrics(videoId, language).bodyOrThrow<TranslatedLyricsResponse>()
        }

    suspend fun insertLyrics(lyricsBody: LyricsBody): Result<LyricsResponse> =
        runCatching {
            if (tooManyRequest) {
                throw IllegalStateException("Too many requests, please wait before trying again.")
            }
            if (isInsertingLyrics && insertingLyrics.first == lyricsBody.videoId) {
                throw IllegalStateException("Already inserting lyrics, please wait until the current operation is complete.")
            }
            insertingLyrics = lyricsBody.videoId to true
            val hmacTimestamp =
                hmacService.getMacTimestampPair(
                    HmacUri.BASE_HMAC_URI,
                )
            lyricsService.insertLyrics(lyricsBody, hmacTimestamp).bodyOrThrow<LyricsResponse>()
        }

    suspend fun insertTranslatedLyrics(translatedLyricsBody: TranslatedLyricsBody): Result<TranslatedLyricsResponse> =
        runCatching {
            if (translatedLyricsBody.language.length != 2) {
                throw IllegalArgumentException("Language code must be a 2-letter code")
            }
            if (isInsertingTranslatedLyrics && insertingTranslatedLyrics.first == translatedLyricsBody.videoId) {
                throw IllegalStateException("Already inserting translated lyrics, please wait until the current operation is complete.")
            }
            insertingTranslatedLyrics = translatedLyricsBody.videoId to true
            val hmacTimestamp =
                hmacService.getMacTimestampPair(
                    HmacUri.TRANSLATED_HMAC_URI,
                )
            lyricsService.insertTranslatedLyrics(translatedLyricsBody, hmacTimestamp).bodyOrThrow<TranslatedLyricsResponse>()
        }

    suspend fun voteLyrics(
        lyricsId: String,
        upvote: Boolean,
    ): Result<LyricsResponse> =
        runCatching {
            val hmacTimestamp =
                hmacService.getMacTimestampPair(
                    HmacUri.VOTE_HMAC_URI,
                )
            lyricsService.voteLyrics(lyricsId, upvote, hmacTimestamp).bodyOrThrow<LyricsResponse>()
        }

    suspend fun voteTranslatedLyrics(
        translatedLyricsId: String,
        upvote: Boolean,
    ): Result<TranslatedLyricsResponse> =
        runCatching {
            val hmacTimestamp =
                hmacService.getMacTimestampPair(
                    HmacUri.VOTE_TRANSLATED_HMAC_URI,
                )
            lyricsService.voteTranslatedLyrics(translatedLyricsId, upvote, hmacTimestamp).bodyOrThrow<TranslatedLyricsResponse>()
        }

    /**
     * Fuzzy LRCLIB fetch with client-side best-match selection.
     *
     * Chain: field search (track+artist) → track-only search → exact /api/get
     * fallback. Within a result set: synced first, then smallest duration diff,
     * then newest id; entries >30s off are rejected as different songs.
     */
    suspend fun searchLrclibLyrics(
        q_track: String,
        q_artist: String,
        duration: Int?,
        album: String? = null,
    ) = runCatching {
        Logger.d(TAG, "fetchLyrics track=$q_track artist=$q_artist")
        val fromFields = fetchLrclibList { lyricsService.searchLrclibByFields(q_track, q_artist) }
        val picked = pickBestLrclib(fromFields, duration)
        if (picked != null) return@runCatching toLyrics(picked)
        Logger.d(TAG, "LRCLIB field search empty, trying track-only")
        val trackOnly = fetchLrclibList { lyricsService.searchLrclibTrackOnly(q_track) }
        val pickedTrackOnly = pickBestLrclib(trackOnly, duration)
        if (pickedTrackOnly != null) return@runCatching toLyrics(pickedTrackOnly)
        if (!album.isNullOrBlank() && duration != null) {
            Logger.d(TAG, "LRCLIB track-only empty, trying exact /api/get")
            val exact =
                runCatching {
                    lyricsService.getLrclibExact(q_track, q_artist, album, duration)
                        .body<LrclibObject>()
                }.getOrNull()
            if (exact != null) return@runCatching toLyrics(exact)
        }
        Logger.d(TAG, "LRCLIB: no lyrics found")
        null
    }

    private suspend fun fetchLrclibList(
        call: suspend () -> HttpResponse,
    ): List<LrclibObject> =
        try {
            call().body()
        } catch (e: Exception) {
            Logger.w(TAG, "LRCLIB request failed: ${e.message}")
            throw e
        }

    private fun pickBestLrclib(
        results: List<LrclibObject>,
        duration: Int?,
    ): LrclibObject? {
        val songDur = duration ?: 0
        Logger.d(TAG, "LRCLIB: search returned ${results.size} results")
        if (results.isEmpty()) return null
        data class Scored(val obj: LrclibObject, val hasSync: Boolean, val diff: Int)
        val scored =
            results.map { r ->
                val hasSync = !r.syncedLyrics.isNullOrEmpty()
                val dur = r.duration?.takeIf { it > 0f }?.toInt()
                val diff =
                    if (dur == null || songDur <= 0) {
                        9999
                    } else {
                        abs(dur - songDur)
                    }
                Scored(r, hasSync, diff)
            }
        Logger.d(TAG, "LRCLIB: ${scored.count { it.hasSync }} with synced, ${scored.count { !it.hasSync }} without")
        Logger.d(TAG, "LRCLIB: song duration=${songDur}s; top picks: " + scored.take(3).joinToString {
            "[id${it.obj.id} dur${it.obj.duration?.toInt()} hasSync${it.hasSync} diff${it.diff}]"
        })
        val eligible = scored.filter { it.diff <= 30 }
        val best =
            eligible.sortedWith(
                compareByDescending<Scored> { it.hasSync }
                    .thenBy { it.diff }
                    .thenByDescending { it.obj.id ?: 0 },
            ).firstOrNull() ?: return null
        Logger.d(TAG, "LRCLIB: choosing id=${best.obj.id} dur=${best.obj.duration?.toInt()} hasSync=${best.hasSync} diff=${best.diff}")
        return best.obj
    }

    private fun toLyrics(obj: LrclibObject): Lyrics? {
        val syncedLyrics = obj.syncedLyrics
        val plainLyrics = obj.plainLyrics
        Logger.d(TAG, "Parsed: synced=${syncedLyrics?.length ?: 0} plain=${plainLyrics?.length ?: 0}")
        return if (!syncedLyrics.isNullOrEmpty()) {
            parseSyncedLyrics(syncedLyrics.trim())
        } else if (!plainLyrics.isNullOrEmpty()) {
            parseUnsyncedLyrics(plainLyrics)
        } else {
            null
        }.also {
            Logger.d(TAG, "Returning lyrics to caller: ${if (it == null) "null" else "ok"}")
        }
    }

    suspend fun searchBetterLyrics(
        q_track: String,
        q_artist: String,
        durationSeconds: Int?,
    ) = runCatching {
        val rs =
            lyricsService
                .searchBetterLyrics(
                    q_track = q_track,
                    q_artist = q_artist,
                    durationSeconds = durationSeconds,
                ).body<BetterLyricsResponse>()
        rs.ttml
    }

    suspend fun searchBetterLyricsProvider(
        provider: String,
        q_track: String,
        q_artist: String,
        album: String?,
        durationSeconds: Int?,
    ) = runCatching {
        val response =
            lyricsService.searchBetterLyricsProvider(
                provider = provider,
                q_track = q_track,
                q_artist = q_artist,
                album = album,
                durationSeconds = durationSeconds,
            )
        if (response.status.value !in 200..299) {
            throw IllegalStateException("$provider lyrics request failed: HTTP ${response.status.value}")
        }
        response.body<BetterLyricsProviderResponse>().lyrics
    }

    suspend fun searchUnisonLyrics(
        videoId: String,
        song: String,
        artist: String,
        album: String?,
        durationSeconds: Int?,
    ) = lyricsService.searchUnisonLyrics(videoId, song, artist, album, durationSeconds)

    suspend fun searchNeteaseLyrics(
        track: String,
        artist: String,
        durationSeconds: Int?,
    ): Result<String?> =
        runCatching {
            val search = lyricsService.searchNeteaseSongs("$track $artist")
            if (search.status.value !in 200..299) {
                throw IllegalStateException("NetEase search failed: HTTP ${search.status.value}")
            }
            val songs =
                Json.parseToJsonElement(search.bodyAsText())
                    .jsonObject["result"]
                    ?.jsonObject
                    ?.get("songs")
                    ?.jsonArray
                    .orEmpty()
            val normalizedTitle = track.lowercase().filter { it.isLetterOrDigit() }
            val normalizedArtist = artist.lowercase().filter { it.isLetterOrDigit() }
            val matches =
                songs.mapNotNull { item ->
                    val song = item.jsonObject
                    val id = song["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                    val title = song["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val titleKey = title.lowercase().filter { it.isLetterOrDigit() }
                    val artists =
                        (song["artists"] ?: song["ar"])?.jsonArray.orEmpty().mapNotNull { entry ->
                            entry.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                        }
                    val artistKey = artists.joinToString(" ").lowercase().filter { it.isLetterOrDigit() }
                    val titleMatches = titleKey == normalizedTitle || titleKey.contains(normalizedTitle) || normalizedTitle.contains(titleKey)
                    val artistMatches = artistKey.contains(normalizedArtist) || normalizedArtist.contains(artistKey)
                    if (!titleMatches || !artistMatches) return@mapNotNull null
                    val durationMs = song["duration"]?.jsonPrimitive?.longOrNull ?: song["dt"]?.jsonPrimitive?.longOrNull
                    val durationDiff = if (durationSeconds != null && durationMs != null) kotlin.math.abs(durationMs / 1000L - durationSeconds) else 0L
                    if (durationDiff > 10L) return@mapNotNull null
                    Triple(id, durationDiff, if (titleKey == normalizedTitle) 0 else 1)
                }
            val songId = matches.minWithOrNull(compareBy<Triple<Long, Long, Int>> { it.second }.thenBy { it.third })?.first
                ?: return@runCatching null
            val lyricResponse = lyricsService.getNeteaseLyrics(songId)
            if (lyricResponse.status.value !in 200..299) {
                throw IllegalStateException("NetEase lyrics failed: HTTP ${lyricResponse.status.value}")
            }
            Json.parseToJsonElement(lyricResponse.bodyAsText())
                .jsonObject["lrc"]
                ?.jsonObject
                ?.get("lyric")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.takeIf { it.isNotBlank() }
        }

    suspend fun searchLrcRedLyrics(
        track: String,
        artist: String,
        album: String?,
        durationSeconds: Int?,
    ): Result<Pair<String, String>?> =
        runCatching {
            val matchResponse = lyricsService.searchLrcRedMatch(track, artist, album, durationSeconds)
            if (matchResponse.status.value !in 200..299) {
                throw IllegalStateException("lrc.red match failed: HTTP ${matchResponse.status.value}")
            }
            val hits =
                Json.parseToJsonElement(matchResponse.bodyAsText())
                    .jsonObject["hits"]
                    ?.jsonArray
                    .orEmpty()
            val isrc =
                hits.firstOrNull()
                    ?.jsonObject
                    ?.get("isrc")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    ?.takeIf { it.isNotBlank() }
                    ?: return@runCatching null
            val songResponse = lyricsService.getLrcRedSong(isrc)
            if (songResponse.status.value !in 200..299) {
                throw IllegalStateException("lrc.red lyric fetch failed: HTTP ${songResponse.status.value}")
            }
            val song = Json.parseToJsonElement(songResponse.bodyAsText()).jsonObject
            val ttml = song["source"]?.jsonPrimitive?.contentOrNull
            if (ttml.isNullOrBlank()) null else ttml to isrc
        }

    suspend fun searchAMArtist(
        name: String,
        limit: Int = 5,
    ): Result<List<AMArtistResource>> =
        runCatching {
            val response = lyricsService.searchAMArtist(name, limit)
            if (response.status.value !in 200..299) {
                throw Exception("AM search failed: ${response.status.value}")
            }
            val parsed = response.body<AMSearchResponse>()
            val resources = parsed.resources?.artists.orEmpty()
            // Keep the search ranking from results.data; fall back to the resources map order.
            parsed.results
                ?.artists
                ?.data
                ?.mapNotNull { resources[it.id] }
                ?: resources.values.toList()
        }

    /**
     * Fetch a single artist by id, including [AMEditorialArtwork] (name-logo PNG) and keyColor.
     * Returns null when the id is not present in the response.
     */
    suspend fun getAMArtist(id: String): Result<AMArtistResource?> =
        runCatching {
            val response = lyricsService.getAMArtist(id)
            if (response.status.value !in 200..299) {
                throw Exception("AM artist fetch failed: ${response.status.value}")
            }
            response
                .body<AMSearchResponse>()
                .resources
                ?.artists
                ?.get(id)
        }

    /**
     * Search the AM catalog for albums, ranked the way AM ranked them. Each result already carries
     * its animated artwork when it has one, so the caller needs no follow-up request.
     */
    suspend fun searchAMAlbum(
        query: String,
        limit: Int = 5,
    ): Result<List<AMAlbumResource>> =
        runCatching {
            val response = lyricsService.searchAMAlbum(query, limit)
            if (response.status.value !in 200..299) {
                throw Exception("AM album search failed: ${response.status.value}")
            }
            val parsed = response.body<AMSearchResponse>()
            val resources = parsed.resources?.albums.orEmpty()
            // Keep the search ranking from results.data; fall back to the resources map order.
            parsed.results
                ?.albums
                ?.data
                ?.mapNotNull { resources[it.id] }
                ?: resources.values.toList()
        }

    /**
     * Tracks reached by title, each paired with the album it appears on.
     *
     * The pairing comes from `relationships.albums`, never from the flat `resources.albums` map:
     * that map holds every album any hit belongs to, so reading an album out of it directly
     * attaches whichever release happens to carry artwork to whatever track was searched for.
     * Order follows the search ranking; the caller still decides which hit is the right track.
     */
    suspend fun searchAMSongsWithAlbums(
        query: String,
        limit: Int = 5,
    ): Result<List<AMSongWithAlbum>> =
        runCatching {
            val response = lyricsService.searchAMSongs(query, limit)
            if (response.status.value !in 200..299) {
                throw Exception("AM song search failed: ${response.status.value}")
            }
            val parsed = response.body<AMSearchResponse>()
            val songs = parsed.resources?.songs.orEmpty()
            val albums = parsed.resources?.albums.orEmpty()
            val ranked =
                parsed.results
                    ?.songs
                    ?.data
                    ?.mapNotNull { songs[it.id] }
                    ?: songs.values.toList()
            ranked.mapNotNull { song ->
                val albumId =
                    song.relationships
                        ?.albums
                        ?.data
                        ?.firstOrNull()
                        ?.id
                val album = albumId?.let { albums[it] } ?: return@mapNotNull null
                AMSongWithAlbum(
                    songName = song.attributes?.name,
                    artistName = song.attributes?.artistName,
                    durationInMillis = song.attributes?.durationInMillis,
                    album = album,
                )
            }
        }

    /**
     * Resolve an animated-artwork master playlist down to the single rendition worth playing, and
     * return its media-playlist url.
     *
     * Doing this here rather than leaving it to the player is what makes the two platforms agree:
     * mpv defaults to `--hls-bitrate=max` and would take the top of the ladder — on a measured
     * artwork that is 2048x2732 10-bit HEVC at 20 Mbps, 52 MB for a 22-second loop — while
     * ExoPlayer would pick by its own bandwidth estimate. Handing both a chosen rendition removes
     * the question. Returns null when the url is not a master playlist.
     */
    suspend fun selectAMRendition(
        masterUrl: String,
        minWidth: Int,
    ): Result<String?> =
        runCatching {
            val response = lyricsService.fetchAMHlsPlaylist(masterUrl)
            if (response.status.value !in 200..299) {
                throw Exception("AM playlist fetch failed: ${response.status.value}")
            }
            parseAMHlsVariants(response.bodyAsText(), masterUrl)
                .pickAMRendition(minWidth)
                ?.uri
        }

    private suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
        if (this.status.value == 429) {
            tooManyRequest = true
            Logger.e(TAG, "Too many requests: ${this.status.value}")
        } else {
            tooManyRequest = false
        }
        try {
            val data = body<BaseResponse<T>>()
            if (data.error != null) {
                val error = data.error
                Logger.e(TAG, "Error response: ${error.reason} (code: ${error.code})")
                throw Exception("Error response: ${error.reason} (code: ${error.code})")
            }
            return data.data ?: throw Exception("Response data is null")
        } catch (e: Exception) {
            throw e
        }
    }
}