package com.example.model

/**
 * Represents a storage folder/location added by the user to be scanned and served over HTTP.
 */
data class MusicLocation(
    val id: String,
    val name: String,
    val uriString: String,
    val trackCount: Int = 0,
    val isSystemLibrary: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis()
)
