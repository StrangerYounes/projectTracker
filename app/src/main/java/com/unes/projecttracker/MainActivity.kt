package com.unes.projecttracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.unes.projecttracker.data.local.AppDatabase
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.navigation.AppNavigation
import com.unes.projecttracker.ui.project.ProjectViewModel
import com.unes.projecttracker.ui.theme.ProjectTrackerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ProjectViewModel by viewModels {
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ProjectRepository(database.projectDao())
        val backupRepository = BackupRepository(database.projectDao(), database.categoryDao(), database.expenseDao())
        ProjectViewModel.Factory(repository, database.expenseDao(), backupRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProjectTrackerTheme {
                AppNavigation(viewModel = viewModel)
            }
        }
    }
}
