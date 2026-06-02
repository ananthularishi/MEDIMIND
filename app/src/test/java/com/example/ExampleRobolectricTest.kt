package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.ui.MediMindViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `test activity launch`() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      assertNotNull(scenario)
    }
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MediMind", appName)
  }

  @Test
  fun `test viewModel creation`() {
    val application = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = MediMindViewModel(application)
    assertNotNull(viewModel)
  }

  @Test
  fun `test globalSnoozeEnabled default and toggle`() {
    val application = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = MediMindViewModel(application)
    // Verify default value is true
    assertEquals(true, viewModel.globalSnoozeEnabled.value)
    
    // Verify toggle works
    viewModel.globalSnoozeEnabled.value = false
    assertEquals(false, viewModel.globalSnoozeEnabled.value)
    
    viewModel.globalSnoozeEnabled.value = true
    assertEquals(true, viewModel.globalSnoozeEnabled.value)
  }
}
