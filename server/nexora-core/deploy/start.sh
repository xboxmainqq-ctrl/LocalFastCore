#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
if [ ! -f server.jar ]; then
  echo "NEXORA: server.jar is missing. Upload the packaged server.jar beside this script." >&2
  exit 1
fi
if [ -f server.jar.sha256 ]; then
  if ! command -v sha256sum >/dev/null 2>&1; then
    echo "NEXORA: sha256sum is required to verify server.jar before launch." >&2
    exit 1
  fi
  sha256sum -c server.jar.sha256
fi
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}java"
if ! command -v "$JAVA_BIN" >/dev/null 2>&1; then
  echo "NEXORA requires Java 21 or newer. Set JAVA_HOME or put java on PATH." >&2
  exit 1
fi
JAVA_VERSION=$("$JAVA_BIN" -version 2>&1 | sed -n '1s/.*version "\([0-9][0-9]*\).*/\1/p')
if [ -z "$JAVA_VERSION" ] || [ "$JAVA_VERSION" -lt 21 ]; then
  echo "NEXORA requires Java 21 or newer; detected: ${JAVA_VERSION:-unknown}" >&2
  exit 1
fi
exec "$JAVA_BIN" ${JAVA_OPTS:-} -jar server.jar "$@"
