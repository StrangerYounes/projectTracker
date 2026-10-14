package com.unes.projecttracker.data.repository

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and writes documents chosen through the system file picker. */
class DocumentIo(private val resolver: ContentResolver) {

    suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        // "wt" truncates when overwriting an existing file.
        val stream = resolver.openOutputStream(uri, "wt") ?: error("Couldn't open the file for writing")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    suspend fun readText(uri: Uri, maxBytes: Long = 50L * 1024 * 1024): String = withContext(Dispatchers.IO) {
        val stream = resolver.openInputStream(uri) ?: error("Couldn't open the file")
        stream.use { input ->
            val bytes = input.readBytes()
            require(bytes.size <= maxBytes) { "The file is too large" }
            String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
        }
    }
}

/** Suggested file names for exports, e.g. "house-renovation-2026-10-14.json". */
object ExportNames {
    fun slug(name: String): String =
        name.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-').ifEmpty { "project" }.take(40)

    fun backupAll(today: String) = "project-tracker-backup-$today.json"
    fun backupProject(projectName: String, today: String) = "${slug(projectName)}-$today.json"
    fun csvAll(today: String) = "project-tracker-expenses-$today.csv"
    fun csvProject(projectName: String, today: String) = "${slug(projectName)}-$today.csv"
}
