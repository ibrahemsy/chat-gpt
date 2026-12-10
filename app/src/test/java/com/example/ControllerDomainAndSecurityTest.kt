package com.example

import com.example.core.security.TokenValidator
import com.example.data.repository.RepoUrlParser
import com.example.domain.model.BuildStatus
import com.example.domain.model.FollowUpSchedule
import com.example.domain.model.GitHubWorkflowRun
import com.example.worker.ScheduleEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControllerDomainAndSecurityTest {

  @Test
  fun `repo url parser handles full url, dot git, and owner slash repo`() {
    val p1 = RepoUrlParser.parse("https://github.com/gfa437926-tech/metra2027")
    assertNotNull(p1)
    assertEquals("gfa437926-tech", p1!!.owner)
    assertEquals("metra2027", p1.name)
    assertEquals("https://github.com/gfa437926-tech/metra2027", p1.url)

    val p2 = RepoUrlParser.parse("octocat/hello-world.git/")
    assertNotNull(p2)
    assertEquals("octocat", p2!!.owner)
    assertEquals("hello-world", p2.name)

    assertNull(RepoUrlParser.parse("https://gitlab.com/foo/bar"))
    assertNull(RepoUrlParser.parse("invalid"))
  }

  @Test
  fun `token validator and log sanitizer protect credentials`() {
    assertFalse(TokenValidator.validateGitHubToken("").isValid)
    assertFalse(TokenValidator.validateGitHubToken("short").isValid)
    assertFalse(TokenValidator.validateGitHubToken("ghp_abc def 1234567890").isValid)

    val valid = TokenValidator.validateGitHubToken("github_pat_1234567890abcdef123456")
    assertTrue(valid.isValid)
    assertTrue(valid.isStandardGitHubPrefix)

    val masked = TokenValidator.maskToken("ghp_1234567890abcdefghij")
    assertTrue(masked.startsWith("ghp_"))
    assertTrue(masked.contains("••••"))
    assertFalse(masked.contains("567890"))

    val sanitized =
      TokenValidator.sanitizeForLog(
        "Auth failed with Bearer ghp_secret1234567890abcdefghij in header"
      )
    assertFalse(sanitized.contains("ghp_secret"))
    assertTrue(sanitized.contains("[REDACTED"))
  }

  @Test
  fun `schedule evaluator respects enabled, paused, repetitions, and time windows`() {
    val base =
      FollowUpSchedule(
        id = 1,
        projectId = 1,
        messageId = 1,
        enabled = true,
        isPaused = false,
        intervalMinutes = 30,
        maxRepetitions = 3,
        completedRepetitions = 1,
        startHour = 9,
        startMinute = 0,
        stopHour = 21,
        stopMinute = 0,
        nextRunAt = 1_000L,
      )

    assertTrue(ScheduleEvaluator.shouldTriggerNow(base, nowMillis = 2_000L, currentHour = 12, currentMinute = 0))
    assertFalse(ScheduleEvaluator.shouldTriggerNow(base, nowMillis = 500L, currentHour = 12, currentMinute = 0))
    assertFalse(ScheduleEvaluator.shouldTriggerNow(base, nowMillis = 2_000L, currentHour = 23, currentMinute = 0))
    assertFalse(
      ScheduleEvaluator.shouldTriggerNow(base.copy(isPaused = true), nowMillis = 2_000L, currentHour = 12, currentMinute = 0)
    )
    assertFalse(
      ScheduleEvaluator.shouldTriggerNow(
        base.copy(completedRepetitions = 3),
        nowMillis = 2_000L,
        currentHour = 12,
        currentMinute = 0,
      )
    )
    assertTrue(ScheduleEvaluator.isWithinTimeWindow(23, 30, 22, 0, 6, 0))
    assertFalse(ScheduleEvaluator.isWithinTimeWindow(15, 0, 22, 0, 6, 0))
  }

  @Test
  fun `schedule evaluator handles overnight boundaries and unlimited repetitions`() {
    val overnight = FollowUpSchedule(
      id = 2,
      projectId = 1,
      messageId = 1,
      enabled = true,
      isPaused = false,
      maxRepetitions = 0,
      completedRepetitions = 500,
      startHour = 22,
      startMinute = 0,
      stopHour = 6,
      stopMinute = 0,
      nextRunAt = null,
    )

    assertTrue(ScheduleEvaluator.shouldTriggerNow(overnight, 10_000L, 22, 0))
    assertTrue(ScheduleEvaluator.shouldTriggerNow(overnight, 10_000L, 23, 59))
    assertTrue(ScheduleEvaluator.shouldTriggerNow(overnight, 10_000L, 0, 0))
    assertTrue(ScheduleEvaluator.shouldTriggerNow(overnight, 10_000L, 6, 0))
    assertFalse(ScheduleEvaluator.shouldTriggerNow(overnight, 10_000L, 6, 1))
  }

  @Test
  fun `workflow run maps status and conclusion accurately`() {
    val ok = GitHubWorkflowRun(1, "CI", "completed", "success", "main", "abc", "push", 1, null, null, "")
    val fail = ok.copy(conclusion = "failure")
    val running = ok.copy(status = "in_progress", conclusion = null)
    val queued = ok.copy(status = "queued", conclusion = null)

    assertEquals(BuildStatus.SUCCESS, ok.buildStatus)
    assertEquals(BuildStatus.FAILURE, fail.buildStatus)
    assertEquals(BuildStatus.RUNNING, running.buildStatus)
    assertEquals(BuildStatus.PENDING, queued.buildStatus)
  }
}
