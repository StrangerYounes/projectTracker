package com.unes.projecttracker.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: ProjectDao

    @Before
    fun createDb() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.projectDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun insertAndGetProject() = runBlocking {
        val entity = ProjectEntity(
            id = "test-uuid-1",
            name = "Test Project",
            description = "Test Description",
            currency = "USD",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.insertProject(entity)

        val retrieved = dao.getProjectByIdDirect("test-uuid-1")
        assertNotNull(retrieved)
        assertEquals("Test Project", retrieved?.name)

        val list = dao.getProjects().first()
        assertEquals(1, list.size)
        assertEquals("test-uuid-1", list.first().id)
    }

    @Test
    fun deleteProject() = runBlocking {
        val entity = ProjectEntity(
            id = "test-uuid-2",
            name = "To Delete",
            description = null,
            currency = "EUR",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.insertProject(entity)
        dao.deleteProjectById("test-uuid-2")

        val retrieved = dao.getProjectByIdDirect("test-uuid-2")
        assertNull(retrieved)
    }
}
