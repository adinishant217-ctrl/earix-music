package com.maxrave.data.processing

/** Desktop keeps the existing Kotlin implementation until a desktop Rust binary is shipped. */
internal actual object RustDataProcessing {
    actual fun normalizeSearchResults(input: String): String? = null
    actual fun filterSortSearchResults(input: String, query: String, limit: UInt): String? = null
    actual fun normalizeMetadata(input: String): String? = null
    actual fun normalizeMetadataBatch(input: String): String? = null
    actual fun normalizePlaylistBatch(input: String): String? = null
}
