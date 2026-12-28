package com.maxrave.data.rust

import com.maxrave.common.rust.RustCore

/**
 * Data-module adapter to the shared UniFFI bridge. Every method is fail-open; callers retain
 * their Kotlin result whenever the native runtime is unavailable or rejects the input.
 */
internal object RustEngine {
    fun normalizeSearchResults(input: String): String? = RustCore.normalizeSearchResults(input)

    fun filterSortSearchResults(input: String, query: String, limit: UInt): String? =
        RustCore.filterSortSearchResults(input, query, limit)

    fun normalizeMetadata(input: String): String? = RustCore.normalizeMetadata(input)

    fun normalizeMetadataBatch(input: String): String? = RustCore.normalizeMetadataBatch(input)

    fun normalizePlaylistBatch(input: String): String? = RustCore.normalizePlaylistBatch(input)

    fun parseLyrics(input: String): String? = RustCore.parseLrcJson(input)
}
