
#!/bin/sh

#
# Copyright © 2015-2024 the original authors.
#
# Licensed under the Apache License, Version 2.0.
#

APP_NAME="Gradle"
APP_BASE_NAME=${0##*/}

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P) || exit 1

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

if [ ! -f "$CLASSPATH" ]; then
    echo "ERROR: gradle-wrapper.jar not found."
    echo "Expected: $CLASSPATH"
    exit 1
fi

exec java ${JAVA_OPTS:-} ${GRADLE_OPTS:-} \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain "$@"
