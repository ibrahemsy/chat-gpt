package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectControllerInstrumentedTest {

  @Test
  fun applicationUsesExpectedPackageId() {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
  }

  @Test
  fun localDatabaseSeedsDefaultMessageAndMonitoringProject() = runBlocking {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val database = AppDatabase.create(context, inMemory = true)

    try {
      AppDatabase.ensureSeeded(database)

      val projects = database.projectDao().getAllOnce()
      val messages = database.messageDao().getAllOnce()

      assertFalse("The initial project list must not be empty", projects.isEmpty())
      assertTrue(
        "The METRA sample repository should be available for first-run monitoring",
        projects.any {
          it.name == "METRA 2027" &&
            it.repoOwner == "gfa437926-tech" &&
            it.repoName == "metra2027"
        },
      )
      assertTrue(
        "The required Arabic default handoff message must be seeded",
        messages.any {
          it.isDefault && it.content == AppDatabase.REQUIRED_DEFAULT_ARABIC_MESSAGE
        },
      )
    } finally {
      database.close()
    }
  }
}
