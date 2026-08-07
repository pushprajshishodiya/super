#!/usr/bin/env bash
#
# Downloads gradle/wrapper/gradle-wrapper.jar -- the one binary this repo
# couldn't include (it was assembled without a JDK compiler or network
# access to produce/fetch it). Run this once from the project root (the
# folder containing `gradlew`), or let CI run it automatically.
#
# Usage:
#   cd SuperDevice
#   ./scripts/fetch-gradle-wrapper.sh

set -euo pipefail

GRADLE_VERSION="8.7"
WRAPPER_DIR="gradle/wrapper"
WRAPPER_JAR="${WRAPPER_DIR}/gradle-wrapper.jar"
URL_PRIMARY="https://github.com/gradle/gradle/raw/v${GRADLE_VERSION}.0/gradle/wrapper/gradle-wrapper.jar"
URL_FALLBACK="https://raw.githubusercontent.com/gradle/gradle/v${GRADLE_VERSION}.0/gradle/wrapper/gradle-wrapper.jar"

if [[ ! -f "gradlew" ]]; then
  echo "Error: run this from the project root (the folder containing 'gradlew')." >&2
  echo "  e.g. cd SuperDevice && ./scripts/fetch-gradle-wrapper.sh" >&2
  exit 1
fi

mkdir -p "${WRAPPER_DIR}"

download() {
  local url="$1"
  echo "Trying ${url} ..."
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "${WRAPPER_JAR}" "${url}"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "${WRAPPER_JAR}" "${url}"
  else
    echo "Error: neither curl nor wget is available on this system." >&2
    exit 1
  fi
}

echo "Fetching gradle-wrapper.jar for Gradle ${GRADLE_VERSION}..."
download "${URL_PRIMARY}" || download "${URL_FALLBACK}"

# A real jar is a zip archive, so it must start with the 'PK' magic bytes.
# Catches the common failure mode of silently saving an HTML error page
# (e.g. a redirected 404) as if it were the jar.
if [[ "$(head -c 2 "${WRAPPER_JAR}" 2>/dev/null || true)" != "PK" ]]; then
  echo "Error: downloaded file doesn't look like a valid jar (missing 'PK' zip signature)." >&2
  echo "The file has been left at ${WRAPPER_JAR} for inspection; delete it and try again," >&2
  echo "or download manually from:" >&2
  echo "  ${URL_PRIMARY}" >&2
  exit 1
fi

chmod +x gradlew

echo ""
echo "Done. ${WRAPPER_JAR} installed ($(wc -c < "${WRAPPER_JAR}") bytes)."
echo "Verify with: ./gradlew --version"
