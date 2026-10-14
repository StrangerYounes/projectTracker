package com.unes.projecttracker.testutil

import android.net.Uri
import com.unes.projecttracker.data.repository.DataTransfer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

class FakeDataTransfer : DataTransfer {
    val calls = mutableListOf<String>()
    override suspend fun backupAll(uri: Uri) = "Backup saved".also { calls += "backupAll" }
    override suspend fun backupProject(projectId: String, uri: Uri) = "Project exported".also { calls += "backup:$projectId" }
    override suspend fun exportCsv(projectId: String?, uri: Uri) = "Spreadsheet (CSV) saved".also { calls += "csv:$projectId" }
    override suspend fun restore(uri: Uri) = "Restored".also { calls += "restore" }
}
