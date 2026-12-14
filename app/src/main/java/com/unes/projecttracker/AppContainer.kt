package com.unes.projecttracker

import android.app.Application
import android.content.Context
import androidx.room.withTransaction
import com.unes.projecttracker.data.local.AppDatabase
import com.unes.projecttracker.data.preferences.SettingsRepository
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.CsvExporter
import com.unes.projecttracker.data.repository.DataTransfer
import com.unes.projecttracker.data.repository.DefaultDataTransfer
import com.unes.projecttracker.data.repository.DocumentIo
import com.unes.projecttracker.data.repository.EstimateRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository

/** Manual dependency wiring; one instance per process. */
class AppContainer(context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val transaction: suspend (suspend () -> Unit) -> Unit = { block -> database.withTransaction { block() } }

    val projectRepository = ProjectRepository(database.projectDao())
    val expenseRepository = ExpenseRepository(database.expenseDao())
    val categoryRepository = CategoryRepository(database.categoryDao(), database.expenseDao(), transaction, database.estimateDao())
    val estimateRepository = EstimateRepository(database.estimateDao(), transaction)
    val backupRepository = BackupRepository(
        projectDao = database.projectDao(),
        categoryDao = database.categoryDao(),
        expenseDao = database.expenseDao(),
        estimateDao = database.estimateDao(),
        transactionRunner = transaction,
        appVersion = BuildConfig.VERSION_NAME
    )
    val csvExporter = CsvExporter(database.expenseDao(), database.estimateDao())
    val settingsRepository = SettingsRepository(context)
    val documentIo = DocumentIo(context.contentResolver)
    val dataTransfer: DataTransfer = DefaultDataTransfer(backupRepository, csvExporter, documentIo, settingsRepository)
}

class ProjectTrackerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
