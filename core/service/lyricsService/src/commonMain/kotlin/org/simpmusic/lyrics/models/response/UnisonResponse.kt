package org.simpmusic.lyrics.models.response

import kotlinx.serialization.Serializable

@Serializable
data class UnisonEnvelope(
    val success: Boolean = false,
    val data: UnisonLyricsData? = null,
)

@Serializable
data class UnisonLyricsData(
    val lyrics: String? = null,
    val format: String? = null,
    val syncType: String? = null,
    val videoId: String? = null,
    val submitter: UnisonSubmitter? = null,
)

@Serializable
data class UnisonSubmitter(
    val displayName: String? = null,
    val keyId: String? = null,
)
