# Built-in runtime and no remote code loading policy

## Required behavior

The installed Android application must contain its executable application code and all
runtime libraries required by the shipped build. The app must not fetch, install, load,
or execute application code, bytecode, native modules, plugins, or scripts from a remote
server after installation.

## Allowed

- Android platform APIs and libraries packaged into the APK/AAB at build time.
- Kotlin, AndroidX, Jetpack Compose, Room, WorkManager, Retrofit, OkHttp, Moshi and
  other declared dependencies when resolved during the build and packaged in the app.
- Network requests for user-requested GitHub data, OAuth, and other explicitly enabled
  service operations. These requests may return data, not executable application code.
- User-controlled sharing/opening of ChatGPT through Android intents.

## Prohibited

- DexClassLoader, PathClassLoader, InMemoryDexClassLoader, URLClassLoader or equivalent
  remote/dynamic class loaders for application code.
- Downloading APK/DEX/JAR/SO files and loading or executing them.
- Remote plugin systems, dynamic feature delivery, remote JavaScript bundles, or scripts
  fetched from a server and evaluated as application logic.
- Silent ChatGPT message injection or automatic sending.

## Offline behavior

Local projects, message templates, schedules, and history must remain usable without
network connectivity. GitHub synchronization and ChatGPT handoff naturally require
their respective services and connectivity.

## Verification

CI runs `scripts/check-no-runtime-code-loading.sh` against the main Android source tree.
This is a source-level guardrail, not a proof of every runtime behavior; release reviews
must also inspect new dependencies, manifest entries, and networking code.
