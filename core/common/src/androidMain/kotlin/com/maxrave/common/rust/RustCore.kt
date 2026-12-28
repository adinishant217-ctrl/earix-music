package com.maxrave.common.rust

/**
 * UniFFI-backed Android implementation. All failures are contained here so feature modules
 * can fall back to their original Kotlin code.
 */
actual object RustCore {
    actual fun parseLrcJson(input: String): String? =
        runCatching { com.maxrave.common.rust.generated.parseLrcJson(input) }.getOrNull()

    actual fun normalizeSearchResults(input: String): String? =
        runCatching { com.maxrave.common.rust.generated.normalizeSearchResults(input) }.getOrNull()

    actual fun filterSortSearchResults(input: String, query: String, limit: UInt): String? =
        runCatching {
            com.maxrave.common.rust.generated.filterSortSearchResults(input, query, limit)
        }.getOrNull()

    actual fun normalizeMetadata(input: String): String? =
        runCatching { com.maxrave.common.rust.generated.normalizeMetadataJson(input) }.getOrNull()

    actual fun normalizeMetadataBatch(input: String): String? =
        runCatching { com.maxrave.common.rust.generated.normalizeMetadataBatch(input) }.getOrNull()

    actual fun normalizePlaylistBatch(input: String): String? =
        runCatching { com.maxrave.common.rust.generated.normalizePlaylistBatch(input) }.getOrNull()
}
