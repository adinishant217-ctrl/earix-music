package com.maxrave.common.rust

/** iOS remains on Kotlin until an iOS Rust binary is packaged. */
actual object RustCore {
    actual fun parseLrcJson(input: String): String? = null
    actual fun normalizeSearchResults(input: String): String? = null
    actual fun filterSortSearchResults(input: String, query: String, limit: UInt): String? = null
    actual fun normalizeMetadata(input: String): String? = null
    actual fun normalizeMetadataBatch(input: String): String? = null
    actual fun normalizePlaylistBatch(input: String): String? = null
}
