package com.maxrave.data.rust

/**
 * Android-only, fail-open adapter for the Rust processing core.
 *
 * Callers must keep their existing Kotlin implementation as the fallback. Native loading,
 * FFI conversion, or Rust errors are never allowed to break search, metadata, or playlists.
 */
internal object RustEngine {
    fun normalizeSearchResults(input: String): String? =
        runCatching { com.maxrave.data.rust.normalizeSearchResults(input) }.getOrNull()

    fun filterSortSearchResults(input: String, query: String, limit: UInt): String? =
        runCatching {
            com.maxrave.data.rust.filterSortSearchResults(input, query, limit)
        }.getOrNull()

    fun normalizeMetadata(input: String): String? =
        runCatching { com.maxrave.data.rust.normalizeMetadataJson(input) }.getOrNull()

    fun normalizeMetadataBatch(input: String): String? =
        runCatching { com.maxrave.data.rust.normalizeMetadataBatch(input) }.getOrNull()

    fun normalizePlaylistBatch(input: String): String? =
        runCatching { com.maxrave.data.rust.normalizePlaylistBatch(input) }.getOrNull()

    fun parseLyrics(input: String): List<LyricLine>? =
        runCatching { com.maxrave.data.rust.parseLrc(input) }.getOrNull()
}
