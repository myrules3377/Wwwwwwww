#!/bin/sh
# NOVA launcher for Gradle 8.9. The bootstrap JAR downloads the pinned distribution.
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd) || exit 1
if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD=java
fi
if ! command -v "$JAVACMD" >/dev/null 2>&1 && [ ! -x "$JAVACMD" ]; then
    echo "Java not found. Install JDK 17 or set JAVA_HOME." >&2
    exit 1
fi
exec "$JAVACMD" \
    -Dorg.gradle.appname=gradlew \
    -Dorg.gradle.wrapper.projectdir="$APP_HOME" \
    -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
    org.gradle.wrapper.GradleWrapperMain "$@"
