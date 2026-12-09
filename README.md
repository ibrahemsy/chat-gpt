# ChatGPT Project Controller

Independent Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **Retrofit/OkHttp**, and **WorkManager** to monitor GitHub repositories and streamline reusable follow-up instructions for ChatGPT.

## Features

- **Main Dashboard**: Active project overview, real GitHub latest commit, open pull requests count, latest GitHub Actions status, last successful build, API rate-limit status, and follow-up activity history.
- **Follow-Up Message Manager**: Create, edit, duplicate, search, filter, delete, and switch default instructions anytime. Pre-seeded with:
  > `تابع العمل واستكمل المشروع وسلمني التطبيق جاهز للعمل و النشر`
- **Transparent ChatGPT Handoff**: Copy to clipboard, share via Android Share Sheet, open the ChatGPT app (or `https://chatgpt.com`), and track explicit stages (`Prepared -> Copied -> Shared -> ChatGPT Opened -> Manually Sent by User`) without fake automated injection.
- **GitHub Integration**: Each installation connects to its user's own GitHub account via Fine-Grained Personal Access Token (read-only) or GitHub OAuth Device Flow (public repositories only; the flow requests `public_repo read:user`). Use a Fine-Grained PAT with read-only permissions for private repositories. Inspect repository info, branches, commits, pull requests, workflows, runs, jobs, and logs (when token permissions allow).
- **Project Monitoring & Notifications**: Configurable periodic checks via WorkManager with individual toggles for failed Actions, new commits, new PRs, PR status changes, scheduled reminders, and connection alerts.
- **Follow-Up Scheduler**: Per-project schedule with interval, max repetitions, active time window, pause/resume, next scheduled timestamp, and one-tap reminder notifications.
- **Bilingual UI (Arabic RTL & English LTR)**: Instant in-app language switching and Light/Dark/System themes.
- **Security**: Tokens encrypted via `AndroidKeyStore` AES-256-GCM, cloud backups disabled (`android:allowBackup="false"`), zero hardcoded secrets, and automatic token redaction from logs/errors.

## ChatGPT Account Connection — Important

The current build offers a transparent ChatGPT handoff, **not** a connected ChatGPT identity. OpenAI's "Sign in with ChatGPT" is available to supported partner applications and selected integrations; an Android app cannot claim that it supports this flow without OpenAI's applicable approval and official integration contract. Until then, the app must show ChatGPT as not connected and offer manual copy/share/open.

Do not ask users for their ChatGPT password. Do not mislabel an OpenAI API key as a ChatGPT login: API billing is separate from ChatGPT subscription billing. Do not embed a shared API key in the APK. See [per-user account linking requirements](docs/ACCOUNT_LINKING.md).

## Runtime Independence (Built-in App)

- The application does not download, install, or load executable libraries, plugins, scripts, or code modules after installation.
- Android runtime dependencies declared by Gradle are resolved at build time and packaged into the APK/AAB; they are not fetched from Maven/Gradle servers when the installed app starts.
- Core project data, message templates, schedule definitions, and history are stored locally using Room/DataStore and remain available without a network connection.
- Network access is used only for explicitly configured online features such as GitHub repository monitoring/authentication. Those features necessarily require GitHub connectivity; they do not download app libraries or executable code.
- ChatGPT handoff is a user-controlled Android share/open action. The app does not inject messages into ChatGPT or silently send user content.
- No WebView/CDN JavaScript runtime, remote code loading, dynamic feature delivery, or third-party script loader is part of the application architecture.

## Setup & Configuration

1. No hardcoded secrets or tokens are included in the repository.
2. Open **Settings → GitHub Connection** in the app and connect either:
   - A GitHub Fine-Grained Personal Access Token with least-privilege **read-only** scopes (`Contents`, `Pull requests`, `Actions`, `Metadata`), or
   - Your own GitHub OAuth App **Client ID** using the built-in Device Flow (`public_repo read:user`, public repositories only). Use a Fine-Grained PAT with read-only repository access for private repositories.
3. Initial monitored project configured out of the box (read-only): `https://github.com/gfa437926-tech/metra2027`.

## Build & Verification

Run unit and Robolectric tests, then build the local debug APK:
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Build and install a local debug APK (uses Gradle's standard local debug keystore automatically):
```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

Build a release APK (requires the owner's release signing key configuration):
```bash
./gradlew :app:assembleRelease
```

## Signed Release Build (GitHub Actions)

A production-signed APK can be built from **Actions → Android Release APK → Run workflow** after an owner has configured these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`: Base64 encoding of the private upload keystore file.
- `ANDROID_STORE_PASSWORD`: keystore password.
- `ANDROID_KEY_PASSWORD`: upload-key password.
- `ANDROID_KEY_ALIAS`: alias of the signing key inside the keystore (for example, `upload`).

The workflow restores the keystore only on the ephemeral GitHub runner, runs the runtime-policy scan and unit tests, builds `assembleRelease`, uploads the APK as a 30-day artifact, and removes the temporary keystore. Never commit the keystore or put passwords in source code, issues, pull-request comments, or chat messages. Keep a secure offline backup of the keystore: losing it can prevent updates to an already published app.

The repository does not contain the owner's private signing key. Until the three secrets are configured, the workflow intentionally cannot produce a production-signed APK. The existing CI debug APK is for testing and is not a substitute for a signed release.
