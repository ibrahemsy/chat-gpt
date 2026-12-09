package com.example

import com.example.core.localization.ArabicStrings
import com.example.core.localization.EnglishStrings
import com.example.core.localization.stringsFor
import com.example.data.local.AppDatabase
import com.example.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {

  @Test
  fun `bilingual strings provide complete English and Arabic labels`() {
    val en = stringsFor(AppLanguage.ENGLISH)
    val ar = stringsFor(AppLanguage.ARABIC)
    assertEquals("ChatGPT Project Controller", en.appTitle)
    assertEquals("ChatGPT Project Controller", ar.appTitle)
    assertTrue(en.dashboardTitle.isNotBlank())
    assertTrue(ar.dashboardTitle.isNotBlank())
    assertTrue(EnglishStrings.handoffHonestNotice.isNotBlank())
    assertTrue(ArabicStrings.handoffHonestNotice.isNotBlank())
  }

  @Test
  fun `required initial Arabic default message matches exact specification`() {
    assertEquals(
      "تابع العمل واستكمل المشروع وسلمني التطبيق جاهز للعمل و النشر",
      AppDatabase.REQUIRED_DEFAULT_ARABIC_MESSAGE,
    )
  }
}
