
#!/usr/bin/env bash
set -Eeuo pipefail

GRADLE_VERSION="8.13"
GRADLE_HOME="${GRADLE_HOME:-$HOME/.gradle/manual-gradle-$GRADLE_VERSION}"
GRADLE_BIN="$GRADLE_HOME/gradle-$GRADLE_VERSION/bin/gradle"
GRADLE_ZIP="$RUNNER_TEMP/gradle-$GRADLE_VERSION-bin.zip"

if ! command -v java >/dev/null 2>&1; then
    echo "ERROR: Java is not installed."
    exit 1
fi

if [ ! -x "$GRADLE_BIN" ]; then
    echo "Downloading Gradle $GRADLE_VERSION..."

    mkdir -p "$GRADLE_HOME"

    if [ -n "${RUNNER_TEMP:-}" ]; then
        mkdir -p "$RUNNER_TEMP"
    else
        RUNNER_TEMP="${TMPDIR:-/tmp}"
        GRADLE_ZIP="$RUNNER_TEMP/gradle-$GRADLE_VERSION-bin.zip"
    fi

    curl -fL --retry 3 \
        "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" \
        -o "$GRADLE_ZIP"

    unzip -q -o "$GRADLE_ZIP" -d "$GRADLE_HOME"
    rm -f "$GRADLE_ZIP"
fi

exec "$GRADLE_BIN" "$@"
