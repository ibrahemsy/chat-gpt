package com.example.core.handoff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SafeHttpsUriTest {

  @Test
  fun acceptsOnlyAbsoluteHttpsUrlsWithAHost() {
    val safe = parseSafeHttpsUri("https://github.com/owner/repository?tab=readme")
    assertNotNull(safe)
    assertEquals("github.com", safe?.host)
  }

  @Test
  fun rejectsCleartextOpaqueAndHostlessUrls() {
    assertNull(parseSafeHttpsUri("http://github.com/owner/repository"))
    assertNull(parseSafeHttpsUri("javascript:alert(1)"))
    assertNull(parseSafeHttpsUri("https:/missing-host"))
    assertNull(parseSafeHttpsUri("https:///missing-host"))
  }

  @Test
  fun rejectsCredentialInjectionAndMalformedAuthorities() {
    assertNull(parseSafeHttpsUri("https://user:password@example.com/path"))
    assertNull(parseSafeHttpsUri("https://trusted.example@evil.example/path"))
    assertNull(parseSafeHttpsUri("https://example.com:99999/path"))
    assertNull(parseSafeHttpsUri("https://example.com:abc/path"))
  }

  @Test
  fun rejectsBlankAndControlCharacterInput() {
    assertNull(parseSafeHttpsUri(""))
    assertNull(parseSafeHttpsUri("   "))
    assertNull(parseSafeHttpsUri("https://example.com/\\nheader"))
  }
}
