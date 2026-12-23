package org.simpmusic.lyrics.models.response

import kotlinx.serialization.Serializable

@Serializable
data class BetterLyricsResponse(
    val ttml: String,
)
/** Response shared by Better Lyrics' QQ (QRC) and Kugou (LRC) endpoints. */
@Serializable
data class BetterLyricsProviderResponse(
    val lyrics: String,
    val provider: String? = null,
)

@kotlinx.serialization.Serializable
data class UnisonEnvelope(
    val success: Boolean = false,
    val data: UnisonLyricsData? = null,
)

@kotlinx.serialization.Serializable
data class UnisonLyricsData(
    val videoId: String? = null,
    val lyrics: String? = null,
    val format: String? = null,
    val syncType: String? = null,
    val submitter: UnisonSubmitter? = null,
)

@kotlinx.serialization.Serializable
data class UnisonSubmitter(
    val displayName: String? = null,
    val keyId: String? = null,
)
