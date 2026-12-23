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
