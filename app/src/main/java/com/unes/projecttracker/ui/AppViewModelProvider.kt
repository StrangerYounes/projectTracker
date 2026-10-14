package com.unes.projecttracker.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.unes.projecttracker.AppContainer
import com.unes.projecttracker.ProjectTrackerApp

/** Access to the app's [AppContainer] from a ViewModel factory initializer. */
val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as ProjectTrackerApp).container
