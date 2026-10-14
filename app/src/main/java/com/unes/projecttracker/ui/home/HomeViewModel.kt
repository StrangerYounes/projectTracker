package com.unes.projecttracker.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.ProjectOverview
import com.unes.projecttracker.data.repository.DataTransfer
import com.unes.projecttracker.data.repository.ProjectInput
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.container
import com.unes.projecttracker.ui.util.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the project editor sheet is doing; null when closed. */
sealed interface ProjectEditorTarget {
    data object New : ProjectEditorTarget
    data class Edit(val project: Project) : ProjectEditorTarget
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val active: List<ProjectOverview> = emptyList(),
    val archived: List<ProjectOverview> = emptyList(),
    /** Spending this month across active projects, one entry per currency. */
    val monthTotals: List<Pair<String, Long>> = emptyList(),
    val editor: ProjectEditorTarget? = null,
    val deleteTarget: ProjectOverview? = null,
    val showArchived: Boolean = false,
    val message: UiMessage? = null,
    /** Set after creating a project so the screen can open it. */
    val openProjectId: String? = null,
    val isWorking: Boolean = false
) {
    val hasProjects: Boolean get() = active.isNotEmpty() || archived.isNotEmpty()
}

class HomeViewModel(
    private val projectRepository: ProjectRepository,
    private val dataTransfer: DataTransfer
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepository.getProjectOverviews().collect { overviews ->
                val (archived, active) = overviews.partition { it.project.isArchived }
                val monthTotals = active
                    .groupBy { it.project.currency }
                    .map { (currency, list) -> currency to list.sumOf { it.spentThisMonth } }
                    .filter { it.second > 0 }
                    .sortedByDescending { it.second }
                _uiState.update {
                    it.copy(isLoading = false, active = active, archived = archived, monthTotals = monthTotals)
                }
            }
        }
    }

    fun openCreate() = _uiState.update { it.copy(editor = ProjectEditorTarget.New) }
    fun openEdit(project: Project) = _uiState.update { it.copy(editor = ProjectEditorTarget.Edit(project)) }
    fun closeEditor() = _uiState.update { it.copy(editor = null) }

    fun save(input: ProjectInput) {
        val target = _uiState.value.editor ?: return
        _uiState.update { it.copy(editor = null) }
        viewModelScope.launch {
            when (target) {
                ProjectEditorTarget.New -> {
                    val created = projectRepository.createProject(input)
                    _uiState.update { it.copy(openProjectId = created.id) }
                }
                is ProjectEditorTarget.Edit -> {
                    projectRepository.updateProject(target.project.id, input)
                    showMessage("Project updated")
                }
            }
        }
    }

    fun onProjectOpened() = _uiState.update { it.copy(openProjectId = null) }

    fun setArchived(project: Project, archived: Boolean) {
        viewModelScope.launch {
            projectRepository.setArchived(project.id, archived)
            lastArchiveChange = project.id to archived
            _uiState.update {
                it.copy(message = UiMessage(if (archived) "\"${project.name}\" archived" else "\"${project.name}\" restored", "Undo"))
            }
        }
    }

    private var lastArchiveChange: Pair<String, Boolean>? = null

    fun undoArchive() {
        val (id, archived) = lastArchiveChange ?: return
        lastArchiveChange = null
        viewModelScope.launch { projectRepository.setArchived(id, !archived) }
    }

    fun toggleShowArchived() = _uiState.update { it.copy(showArchived = !it.showArchived) }

    fun requestDelete(overview: ProjectOverview) = _uiState.update { it.copy(deleteTarget = overview) }
    fun cancelDelete() = _uiState.update { it.copy(deleteTarget = null) }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { it.copy(deleteTarget = null) }
        viewModelScope.launch {
            projectRepository.deleteProject(target.project.id)
            showMessage("\"${target.project.name}\" deleted")
        }
    }

    fun backupProject(projectId: String, uri: Uri) = runTransfer { dataTransfer.backupProject(projectId, uri) }
    fun exportCsv(projectId: String?, uri: Uri) = runTransfer { dataTransfer.exportCsv(projectId, uri) }
    fun restore(uri: Uri) = runTransfer { dataTransfer.restore(uri) }

    private fun runTransfer(block: suspend () -> String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            val message = block()
            _uiState.update { it.copy(isWorking = false, message = UiMessage(message)) }
        }
    }

    private fun showMessage(text: String) = _uiState.update { it.copy(message = UiMessage(text)) }
    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer { HomeViewModel(container.projectRepository, container.dataTransfer) }
        }
    }
}
