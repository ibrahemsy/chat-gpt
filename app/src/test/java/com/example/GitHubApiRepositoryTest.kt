package com.example

import com.example.core.security.SecureTokenStore
import com.example.data.local.AccountMetaStore
import com.example.data.remote.GitHubApiService
import com.example.data.remote.GitHubBranchCommitRefDto
import com.example.data.remote.GitHubBranchDto
import com.example.data.remote.GitHubCommitAuthorDto
import com.example.data.remote.GitHubCommitDetailDto
import com.example.data.remote.GitHubCommitItemDto
import com.example.data.remote.GitHubDeviceCodeResponseDto
import com.example.data.remote.GitHubDeviceTokenResponseDto
import com.example.data.remote.GitHubJobDto
import com.example.data.remote.GitHubJobsResponseDto
import com.example.data.remote.GitHubOAuthService
import com.example.data.remote.GitHubOwnerDto
import com.example.data.remote.GitHubPullBranchDto
import com.example.data.remote.GitHubPullRequestDto
import com.example.data.remote.GitHubRepoDto
import com.example.data.remote.GitHubUserDto
import com.example.data.remote.GitHubWorkflowRunDto
import com.example.data.remote.GitHubWorkflowRunsResponseDto
import com.example.data.remote.GitHubWorkflowsResponseDto
import com.example.data.repository.GitHubRepository
import com.example.domain.model.BuildStatus
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class GitHubApiRepositoryTest {

  private class InMemoryTokenStore : SecureTokenStore {
    private var token: String? = null

    override fun saveGitHubToken(token: String) {
      this.token = token
    }

    override fun getGitHubToken(): String? = token

    override fun hasGitHubToken(): Boolean = !token.isNullOrBlank()

    override fun clearGitHubToken() {
      token = null
    }

    override fun isHardwareBackedOrEncrypted(): Boolean = true
  }

  private class FakeAccountMetaStore : AccountMetaStore {
    var lastUser: String? = null

    override suspend fun saveGitHubAccountMeta(
      username: String?,
      avatarUrl: String?,
      authMethod: String?,
      scopes: String?,
    ) {
      lastUser = username
    }
  }

  private class FakeGitHubApiService(var failWithCode: Int? = null) : GitHubApiService {
    override suspend fun getAuthenticatedUser(): Response<GitHubUserDto> {
      failWithCode?.let { code ->
        return Response.error(code, "{}".toResponseBody("application/json".toMediaType()))
      }
      return Response.success(GitHubUserDto(login = "basel", name = "Basel", htmlUrl = "https://github.com/basel"))
    }

    override suspend fun getRepository(owner: String, repo: String): Response<GitHubRepoDto> {
      failWithCode?.let { code ->
        return Response.error(code, "{}".toResponseBody("application/json".toMediaType()))
      }
      return Response.success(
        GitHubRepoDto(
          fullName = "$owner/$repo",
          name = repo,
          owner = GitHubOwnerDto(login = owner),
          description = "Monitored project",
          htmlUrl = "https://github.com/$owner/$repo",
          defaultBranch = "main",
        )
      )
    }

    override suspend fun getBranches(owner: String, repo: String, perPage: Int): Response<List<GitHubBranchDto>> =
      Response.success(listOf(GitHubBranchDto("main", GitHubBranchCommitRefDto("1234567abcdef"), true)))

    override suspend fun getCommits(owner: String, repo: String, perPage: Int): Response<List<GitHubCommitItemDto>> =
      Response.success(
        listOf(
          GitHubCommitItemDto(
            sha = "1234567890abcdef",
            commit = GitHubCommitDetailDto("feat: initial", GitHubCommitAuthorDto("dev", "2026-12-01T10:00:00Z")),
            htmlUrl = "https://github.com/$owner/$repo/commit/123",
          )
        )
      )

    override suspend fun getPullRequests(owner: String, repo: String, state: String, perPage: Int): Response<List<GitHubPullRequestDto>> =
      Response.success(
        listOf(
          GitHubPullRequestDto(
            number = 42,
            title = "Add tests",
            state = "open",
            user = GitHubOwnerDto("dev"),
            head = GitHubPullBranchDto("feature/tests"),
            base = GitHubPullBranchDto("main"),
          )
        )
      )

    override suspend fun getWorkflows(owner: String, repo: String, perPage: Int): Response<GitHubWorkflowsResponseDto> =
      Response.success(GitHubWorkflowsResponseDto())

    override suspend fun getWorkflowRuns(owner: String, repo: String, perPage: Int): Response<GitHubWorkflowRunsResponseDto> =
      Response.success(
        GitHubWorkflowRunsResponseDto(
          totalCount = 1,
          workflowRuns =
            listOf(
              GitHubWorkflowRunDto(
                id = 99L,
                name = "Android CI",
                status = "completed",
                conclusion = "success",
                headBranch = "main",
                runNumber = 7,
              )
            ),
        )
      )

    override suspend fun getWorkflowRunJobs(owner: String, repo: String, runId: Long): Response<GitHubJobsResponseDto> =
      Response.success(GitHubJobsResponseDto(totalCount = 1, jobs = listOf(GitHubJobDto(1L, "build", "completed", "success"))))

    override suspend fun getJobLogs(owner: String, repo: String, jobId: Long): Response<ResponseBody> =
      Response.error(403, "forbidden".toResponseBody("text/plain".toMediaType()))
  }

  private class FakeOAuthService : GitHubOAuthService {
    override suspend fun requestDeviceCode(clientId: String, scope: String): Response<GitHubDeviceCodeResponseDto> =
      Response.success(GitHubDeviceCodeResponseDto("dev", "USER-1234", "https://github.com/login/device"))

    override suspend fun pollDeviceToken(clientId: String, deviceCode: String, grantType: String): Response<GitHubDeviceTokenResponseDto> =
      Response.success(GitHubDeviceTokenResponseDto(accessToken = "gho_1234567890abcdef1234"))
  }

  @Test
  fun `github repository fetches real dashboard and handles 401 and 403 errors safely`() = runTest {
    val metaStore = FakeAccountMetaStore()
    val tokenStore = InMemoryTokenStore()
    val api = FakeGitHubApiService()
    val repo = GitHubRepository(api, FakeOAuthService(), tokenStore, metaStore)

    val authResult = repo.verifyAndSavePat("ghp_1234567890abcdefghij")
    assertTrue(authResult.isSuccess)
    assertEquals("basel", authResult.getOrNull()?.login)
    assertEquals("basel", metaStore.lastUser)

    val dashResult = repo.fetchProjectDashboard("gfa437926-tech", "metra2027")
    assertTrue(dashResult.isSuccess)
    val dash = dashResult.getOrNull()!!
    assertEquals("gfa437926-tech/metra2027", dash.repoInfo?.fullName)
    assertEquals(1, dash.openPrCount)
    assertEquals(BuildStatus.SUCCESS, dash.latestRun?.buildStatus)

    val logResult = repo.fetchJobLogs("gfa437926-tech", "metra2027", 1L)
    assertTrue(logResult.isFailure)
    assertTrue(logResult.exceptionOrNull()!!.message!!.contains("Actions:Read"))

    api.failWithCode = 401
    val unauthResult = repo.verifyAndSavePat("ghp_invalid1234567890abcd")
    assertTrue(unauthResult.isFailure)
    assertFalse(unauthResult.exceptionOrNull()!!.message!!.contains("ghp_invalid"))
  }

  @Test
  fun `device oauth does not keep token when authenticated account verification fails`() = runTest {
    val tokenStore = InMemoryTokenStore()
    val repo = GitHubRepository(
      FakeGitHubApiService(failWithCode = 401),
      FakeOAuthService(),
      tokenStore,
      FakeAccountMetaStore(),
    )

    val result = repo.pollDeviceOAuthToken("client-id", "device-code")

    assertTrue(result.isFailure)
    assertFalse(tokenStore.hasGitHubToken())
  }

  @Test
  fun `github repository blocks redundant calls when rate limit remaining is exhausted`() = runTest {
    val metaStore = FakeAccountMetaStore()
    val tokenStore = InMemoryTokenStore()
    val resetFuture = (System.currentTimeMillis() / 1000L) + 1200L
    val headers =
      okhttp3.Headers.headersOf(
        "X-RateLimit-Limit",
        "60",
        "X-RateLimit-Remaining",
        "0",
        "X-RateLimit-Reset",
        resetFuture.toString(),
      )
    val rateLimitedApi =
      object : GitHubApiService by FakeGitHubApiService() {
        var calls = 0

        override suspend fun getRepository(owner: String, repo: String): Response<GitHubRepoDto> {
          calls++
          return Response.error<GitHubRepoDto>(
            "{}".toResponseBody("application/json".toMediaType()),
            okhttp3.Response.Builder()
              .code(403)
              .message("rate limit")
              .protocol(okhttp3.Protocol.HTTP_1_1)
              .request(okhttp3.Request.Builder().url("https://api.github.com/").build())
              .headers(headers)
              .build(),
          )
        }
      }
    val repo = GitHubRepository(rateLimitedApi, FakeOAuthService(), tokenStore, metaStore)
    val first = repo.fetchProjectDashboard("gfa437926-tech", "metra2027")
    assertTrue(first.isFailure)
    assertEquals(1, rateLimitedApi.calls)

    val second = repo.fetchProjectDashboard("gfa437926-tech", "metra2027")
    assertTrue(second.isFailure)
    assertTrue(second.exceptionOrNull()!!.message!!.contains("rate limit"))
    assertEquals(1, rateLimitedApi.calls)
  }
}
