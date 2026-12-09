package com.example.data.remote

import com.example.core.security.SecureTokenStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody
import retrofit2.Response as RetrofitResponse
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GitHubApiService {
  @GET("user")
  suspend fun getAuthenticatedUser(): RetrofitResponse<GitHubUserDto>

  @GET("repos/{owner}/{repo}")
  suspend fun getRepository(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
  ): RetrofitResponse<GitHubRepoDto>

  @GET("repos/{owner}/{repo}/branches")
  suspend fun getBranches(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 30,
  ): RetrofitResponse<List<GitHubBranchDto>>

  @GET("repos/{owner}/{repo}/commits")
  suspend fun getCommits(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 30,
  ): RetrofitResponse<List<GitHubCommitItemDto>>

  @GET("repos/{owner}/{repo}/pulls")
  suspend fun getPullRequests(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("state") state: String = "all",
    @Query("per_page") perPage: Int = 30,
  ): RetrofitResponse<List<GitHubPullRequestDto>>

  @GET("repos/{owner}/{repo}/actions/workflows")
  suspend fun getWorkflows(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 30,
  ): RetrofitResponse<GitHubWorkflowsResponseDto>

  @GET("repos/{owner}/{repo}/actions/runs")
  suspend fun getWorkflowRuns(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Query("per_page") perPage: Int = 25,
  ): RetrofitResponse<GitHubWorkflowRunsResponseDto>

  @GET("repos/{owner}/{repo}/actions/runs/{run_id}/jobs")
  suspend fun getWorkflowRunJobs(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("run_id") runId: Long,
  ): RetrofitResponse<GitHubJobsResponseDto>

  @GET("repos/{owner}/{repo}/actions/jobs/{job_id}/logs")
  suspend fun getJobLogs(
    @Path("owner") owner: String,
    @Path("repo") repo: String,
    @Path("job_id") jobId: Long,
  ): RetrofitResponse<ResponseBody>
}

interface GitHubOAuthService {
  @FormUrlEncoded
  @Headers("Accept: application/json")
  @POST("login/device/code")
  suspend fun requestDeviceCode(
    @Field("client_id") clientId: String,
    @Field("scope") scope: String = "public_repo read:user",
  ): RetrofitResponse<GitHubDeviceCodeResponseDto>

  @FormUrlEncoded
  @Headers("Accept: application/json")
  @POST("login/oauth/access_token")
  suspend fun pollDeviceToken(
    @Field("client_id") clientId: String,
    @Field("device_code") deviceCode: String,
    @Field("grant_type") grantType: String = "urn:ietf:params:oauth:grant-type:device_code",
  ): RetrofitResponse<GitHubDeviceTokenResponseDto>
}

class GitHubAuthInterceptor(private val tokenStore: SecureTokenStore) : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    val original = chain.request()
    val builder =
      original
        .newBuilder()
        .header("Accept", "application/vnd.github+json")
        .header("X-GitHub-Api-Version", "2022-11-28")
        .header("User-Agent", "ChatGPTProjectController-Android")

    val token = tokenStore.getGitHubToken()
    if (!token.isNullOrBlank()) {
      builder.header("Authorization", "Bearer $token")
    }
    return chain.proceed(builder.build())
  }
}

class SafeRetryInterceptor(private val maxRetries: Int = 2) : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    var attempt = 0
    var lastException: IOException? = null
    while (attempt <= maxRetries) {
      try {
        val response = chain.proceed(chain.request())
        if (response.code in listOf(502, 503, 504) && attempt < maxRetries) {
          response.close()
          attempt++
          continue
        }
        return response
      } catch (e: IOException) {
        lastException = e
        if (attempt >= maxRetries) throw e
        attempt++
      }
    }
    throw lastException ?: IOException("Unknown network error")
  }
}

object GitHubNetworkFactory {
  private const val API_BASE_URL = "https://api.github.com/"
  private const val OAUTH_BASE_URL = "https://github.com/"

  fun createMoshi(): Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  fun createOkHttpClient(tokenStore: SecureTokenStore): OkHttpClient {
    return OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .addInterceptor(GitHubAuthInterceptor(tokenStore))
      .addInterceptor(SafeRetryInterceptor(maxRetries = 2))
      .build()
  }

  fun createApiService(
    tokenStore: SecureTokenStore,
    baseUrl: String = API_BASE_URL,
  ): GitHubApiService {
    val retrofit =
      Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(createOkHttpClient(tokenStore))
        .addConverterFactory(MoshiConverterFactory.create(createMoshi()))
        .build()
    return retrofit.create(GitHubApiService::class.java)
  }

  fun createOAuthService(baseUrl: String = OAUTH_BASE_URL): GitHubOAuthService {
    val client =
      OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    val retrofit =
      Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(createMoshi()))
        .build()
    return retrofit.create(GitHubOAuthService::class.java)
  }
}
