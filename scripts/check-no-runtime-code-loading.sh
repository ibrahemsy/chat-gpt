#!/usr/bin/env bash
set -euo pipefail

SOURCE_DIR="app/src/main"
if [[ ! -d "$SOURCE_DIR" ]]; then
  echo "Source directory not found: $SOURCE_DIR" >&2
  exit 1
fi

# Runtime executable-code loading is prohibited. Android/Jetpack dependencies
# resolved by Gradle and packaged into the APK at build time remain permitted.
CODE_PATTERN='DexClassLoader|PathClassLoader|InMemoryDexClassLoader|URLClassLoader|SplitInstallManager|ClassLoader[.]defineClass|loadDex[[:space:]]*\(|System[.]loadLibrary|Runtime[.]getRuntime[[:space:]]*\([[:space:]]*\)[.]exec'
WEB_PATTERN='android[.]webkit[.]WebView|WebView[[:space:]]*\(|addJavascriptInterface|evaluateJavascript[[:space:]]*\(|<WebView'

if grep -R -n -E "$CODE_PATTERN" "$SOURCE_DIR" \
  --include='*.kt' --include='*.java' --include='*.xml' --include='*.js' \
  --include='*.mjs' --include='*.html'; then
  echo "SECURITY POLICY FAILED: runtime executable-code loading API detected." >&2
  exit 1
fi

if grep -R -n -E "$WEB_PATTERN" "$SOURCE_DIR" \
  --include='*.kt' --include='*.java' --include='*.xml' --include='*.js' \
  --include='*.mjs' --include='*.html'; then
  echo "SECURITY POLICY FAILED: WebView/JavaScript bridge detected; remote script execution is not allowed." >&2
  exit 1
fi

echo "Runtime independence policy passed: no dynamic code loader or WebView JavaScript bridge found."
