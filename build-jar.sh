#!/usr/bin/env bash
# Builds the mod jar. Needs JDK 25 and Gradle 9.6.0 (or run `gradle wrapper --gradle-version 9.6.0` once to get ./gradlew).
set -e
if [ -x ./gradlew ]; then ./gradlew build; else gradle build; fi
echo "Jar(s):"; ls build/libs/*.jar
