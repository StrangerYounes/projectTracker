package com.unes.projecttracker.data.repository

import android.net.Uri
import com.unes.projecttracker.data.preferences.SettingsRepository
import kotlinx.coroutines.CancellationException

/**
 * Export/import operations shared by several screens. Each returns a short user-facing
 * message; failures never surface raw exception text.
 */
interface DataTransfer {
    suspend fun backupAll(uri: Uri): String
    suspend fun backupProject(projectId: String, uri: Uri): String
    suspend fun exportCsv(projectId: String?, uri: Uri): String
    suspend fun restore(uri: Uri): String
}

class DefaultDataTransfer(
    private val backupRepository: BackupRepository,
    private val csvExporter: CsvExporter,
    private val documentIo: DocumentIo,
    private val settingsRepository: SettingsRepository
) : DataTransfer {
    override suspend fun backupAll(uri: Uri): String = attempt("Backup failed. Try a different location.") {
        documentIo.writeText(uri, backupRepository.exportAllProjectsJson())
        settingsRepository.setLastBackupAt(System.currentTimeMillis())
        "Backup saved"
    }

    override suspend fun backupProject(projectId: String, uri: Uri): String = attempt("Export failed. Try a different location.") {
        documentIo.writeText(uri, backupRepository.exportProjectJson(projectId))
        "Project exported"
    }

    override suspend fun exportCsv(projectId: String?, uri: Uri): String = attempt("CSV export failed. Try a different location.") {
        documentIo.writeText(uri, csvExporter.exportCsv(projectId))
        "Spreadsheet (CSV) saved"
    }

    override suspend fun restore(uri: Uri): String {
        return try {
            val text = documentIo.readText(uri)
            backupRepository.importJson(text).summary()
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackupFormatException) {
            e.message ?: "This backup can't be restored."
        } catch (e: Exception) {
            "Restore failed. Nothing was changed."
        }
    }

    private suspend fun attempt(failure: String, block: suspend () -> String): String = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        failure
    }
}
