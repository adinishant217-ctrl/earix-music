package com.maxrave.data.processing

import com.maxrave.data.rust.RustEngine

/** Android delegates to UniFFI and fails open to Kotlin on any native failure. */
internal actual object RustDataProcessing {
    actual fun normalizeSearchResults(input: String): String? =
        RustEngine.normalizeSearchResults(input)

    actual fun filterSortSearchResults(input: String, query: String, limit: UInt): String? =
        RustEngine.filterSortSearchResults(input, query, limit)

    actual fun normalizeMetadata(input: String): String? =
        RustEngine.normalizeMetadata(input)

    actual fun normalizeMetadataBatch(input: String): String? =
        RustEngine.normalizeMetadataBatch(input)

    actual fun normalizePlaylistBatch(input: String): String? =
        RustEngine.normalizePlaylistBatch(input)
}
