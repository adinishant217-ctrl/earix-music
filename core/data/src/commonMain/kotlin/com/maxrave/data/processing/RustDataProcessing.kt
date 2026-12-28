package com.maxrave.data.processing

/**
 * Optional native accelerator. A null result means the platform has no Rust runtime or the
 * native call failed; callers must retain and use their original Kotlin result.
 */
internal expect object RustDataProcessing {
    fun normalizeSearchResults(input: String): String?
    fun filterSortSearchResults(input: String, query: String, limit: UInt): String?
    fun normalizeMetadata(input: String): String?
    fun normalizeMetadataBatch(input: String): String?
    fun normalizePlaylistBatch(input: String): String?
}
