package com.maxrave.data.processing

import com.maxrave.domain.data.model.browse.album.Track
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Normalize large album/playlist track batches in Rust while preserving the original Track
 * objects, duplicate entries, and source order. Small collections stay on Kotlin to avoid FFI cost.
 */
internal fun normalizeTrackBatch(tracks: List<Track>): List<Track> {
    if (tracks.size < 32) return tracks
    val payload = buildJsonArray {
        tracks.forEach { track ->
            add(
                buildJsonObject {
                    put("videoId", track.videoId)
                    put("title", track.title)
                    put("duration", track.duration.orEmpty())
                    put("durationSeconds", track.durationSeconds ?: 0)
                    put("artist", track.artists.orEmpty().joinToString(" ") { it.name })
                },
            )
        }
    }.toString()
    val normalized = RustDataProcessing.normalizePlaylistBatch(payload) ?: return tracks
    val metadata = runCatching {
        Json.parseToJsonElement(normalized).jsonArray.map { it.jsonObject }
    }.getOrNull() ?: return tracks
    if (metadata.size != tracks.size) return tracks

    return tracks.mapIndexed { index, track ->
        val item = metadata[index]
        track.copy(
            title = item["title"]?.jsonPrimitive?.content ?: track.title,
            duration = item["duration"]?.jsonPrimitive?.content ?: track.duration,
            durationSeconds = item["durationSeconds"]?.jsonPrimitive?.content?.toIntOrNull()
                ?: track.durationSeconds,
        )
    }
}
