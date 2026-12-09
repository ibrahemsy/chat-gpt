package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubUserDto(
  val login: String,
  val name: String? = null,
  @Json(name = "avatar_url") val avatarUrl: String? = null,
  @Json(name = "html_url") val htmlUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubOwnerDto(
  val login: String = "",
  @Json(name = "avatar_url") val avatarUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubLicenseDto(
  val name: String? = null,
  @Json(name = "spdx_id") val spdxId: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubRepoDto(
  @Json(name = "full_name") val fullName: String,
  val name: String,
  val owner: GitHubOwnerDto? = null,
  val description: String? = null,
  @Json(name = "html_url") val htmlUrl: String = "",
  @Json(name = "default_branch") val defaultBranch: String = "main",
  @Json(name = "private") val isPrivate: Boolean = false,
  @Json(name = "stargazers_count") val stargazersCount: Int = 0,
  @Json(name = "forks_count") val forksCount: Int = 0,
  @Json(name = "open_issues_count") val openIssuesCount: Int = 0,
  val license: GitHubLicenseDto? = null,
  @Json(name = "pushed_at") val pushedAt: String? = null,
  @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubBranchCommitRefDto(val sha: String = "")

@JsonClass(generateAdapter = true)
data class GitHubBranchDto(
  val name: String,
  val commit: GitHubBranchCommitRefDto = GitHubBranchCommitRefDto(),
  @Json(name = "protected") val isProtected: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class GitHubCommitAuthorDto(
  val name: String = "",
  val date: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubCommitDetailDto(
  val message: String = "",
  val author: GitHubCommitAuthorDto? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubCommitItemDto(
  val sha: String = "",
  val commit: GitHubCommitDetailDto = GitHubCommitDetailDto(),
  @Json(name = "html_url") val htmlUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubPullBranchDto(
  val ref: String = "",
  val sha: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubPullRequestDto(
  val number: Int,
  val title: String = "",
  val state: String = "open",
  val draft: Boolean = false,
  val user: GitHubOwnerDto? = null,
  val head: GitHubPullBranchDto? = null,
  val base: GitHubPullBranchDto? = null,
  val body: String? = null,
  @Json(name = "updated_at") val updatedAt: String? = null,
  @Json(name = "created_at") val createdAt: String? = null,
  @Json(name = "html_url") val htmlUrl: String = "",
  @Json(name = "merged_at") val mergedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GitHubWorkflowDto(
  val id: Long,
  val name: String = "",
  val path: String = "",
  val state: String = "",
  @Json(name = "html_url") val htmlUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubWorkflowsResponseDto(
  @Json(name = "total_count") val totalCount: Int = 0,
  val workflows: List<GitHubWorkflowDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubWorkflowRunDto(
  val id: Long,
  val name: String? = null,
  val status: String? = null,
  val conclusion: String? = null,
  @Json(name = "head_branch") val headBranch: String? = null,
  @Json(name = "head_sha") val headSha: String? = null,
  val event: String? = null,
  @Json(name = "run_number") val runNumber: Int = 0,
  @Json(name = "created_at") val createdAt: String? = null,
  @Json(name = "updated_at") val updatedAt: String? = null,
  @Json(name = "html_url") val htmlUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubWorkflowRunsResponseDto(
  @Json(name = "total_count") val totalCount: Int = 0,
  @Json(name = "workflow_runs") val workflowRuns: List<GitHubWorkflowRunDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubJobStepDto(
  val name: String = "",
  val status: String = "",
  val conclusion: String? = null,
  val number: Int = 0,
)

@JsonClass(generateAdapter = true)
data class GitHubJobDto(
  val id: Long,
  val name: String = "",
  val status: String = "",
  val conclusion: String? = null,
  @Json(name = "started_at") val startedAt: String? = null,
  @Json(name = "completed_at") val completedAt: String? = null,
  val steps: List<GitHubJobStepDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubJobsResponseDto(
  @Json(name = "total_count") val totalCount: Int = 0,
  val jobs: List<GitHubJobDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubDeviceCodeResponseDto(
  @Json(name = "device_code") val deviceCode: String = "",
  @Json(name = "user_code") val userCode: String = "",
  @Json(name = "verification_uri") val verificationUri: String = "",
  @Json(name = "expires_in") val expiresIn: Int = 900,
  val interval: Int = 5,
)

@JsonClass(generateAdapter = true)
data class GitHubDeviceTokenResponseDto(
  @Json(name = "access_token") val accessToken: String? = null,
  @Json(name = "token_type") val tokenType: String? = null,
  val scope: String? = null,
  val error: String? = null,
  @Json(name = "error_description") val errorDescription: String? = null,
)
