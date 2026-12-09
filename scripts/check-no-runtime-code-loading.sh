#!/usr/bin/env bash
set -euo pipefail

SOURCE_DIR="app/src/main"
if [[ ! -d "$SOURCE_DIR" ]]; then
  echo "Source directory not found: $SOURCE_DIR" >&2
  exit 1
fi

# Runtime-loaded executable code is prohibited. Normal Android/Jetpack libraries
# packaged into the APK at build time are allowed.
PATTERN='DexClassLoader|PathClassLoader|InMemoryDexClassLoader|URLClassLoader|SplitInstallManager|ClassLoader[.]defineClass|loadDex[[:space:]]*\('

if grep -R -n -E "$PATTERN" "$SOURCE_DIR" --include='*.kt' --include='*.java' --include='*.xml'; then
  echo "SECURITY POLICY FAILED: runtime code-loading API detected." >&2
  exit 1
fi

echo "Runtime code-loading policy passed: no dynamic executable-code loader found."
