package com.maxrave.common.rust

/**
 * Shared, optional Rust accelerator. Null means the platform has no native binary or the call
 * failed, so feature modules must continue through their existing Kotlin implementations.
 */
expect object RustCore {
    fun parseLrcJson(input: String): String?
    fun normalizeSearchResults(input: String): String?
    fun filterSortSearchResults(input: String, query: String, limit: UInt): String?
    fun normalizeMetadata(input: String): String?
    fun normalizeMetadataBatch(input: String): String?
    fun normalizePlaylistBatch(input: String): String?
}
