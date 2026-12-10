#!/bin/sh
APP_HOME=$(cd "$(dirname "$0")")/..
CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar
exec java -jar "$CLASSPATH" "$@"
