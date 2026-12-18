#!/usr/bin/env sh
set -eu
VERSION="9.6.0"
SHA256="bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01"
DIST="gradle-${VERSION}-bin"
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/${DIST}/halcyon"
GRADLE="${BASE}/gradle-${VERSION}/bin/gradle"
if [ ! -x "$GRADLE" ]; then
  mkdir -p "$BASE"
  ARCHIVE="$BASE/${DIST}.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL --retry 3 "https://services.gradle.org/distributions/${DIST}.zip" -o "$ARCHIVE"
  elif command -v wget >/dev/null 2>&1; then
    wget -O "$ARCHIVE" "https://services.gradle.org/distributions/${DIST}.zip"
  else
    echo "Gradle is missing. Install Gradle ${VERSION}, or install curl/wget to bootstrap it." >&2
    exit 1
  fi
  if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL="$(sha256sum "$ARCHIVE" | awk '{print $1}')"
  elif command -v shasum >/dev/null 2>&1; then
    ACTUAL="$(shasum -a 256 "$ARCHIVE" | awk '{print $1}')"
  elif command -v openssl >/dev/null 2>&1; then
    ACTUAL="$(openssl dgst -sha256 "$ARCHIVE" | awk '{print $NF}')"
  else
    rm -f "$ARCHIVE"
    echo "A SHA-256 utility (sha256sum, shasum or openssl) is required to verify Gradle." >&2
    exit 1
  fi
  if [ "$ACTUAL" != "$SHA256" ]; then
    rm -f "$ARCHIVE"
    echo "Gradle distribution checksum mismatch; refusing to install an unverified archive." >&2
    exit 1
  fi
  unzip -q -o "$ARCHIVE" -d "$BASE"
  rm -f "$ARCHIVE"
fi
exec "$GRADLE" "$@"
