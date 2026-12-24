package org.simpmusic.lyrics.models.response

import kotlinx.serialization.Serializable

@Serializable
data class EarixUnisonEnvelope(
    val success: Boolean = false,
    val data: EarixUnisonLyricsData? = null,
)

@Serializable
data class EarixUnisonLyricsData(
    val lyrics: String? = null,
    val format: String? = null,
    val syncType: String? = null,
    val videoId: String? = null,
    val submitter: EarixUnisonSubmitter? = null,
)

@Serializable
data class EarixUnisonSubmitter(
    val displayName: String? = null,
    val keyId: String? = null,
)
