#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
studio="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
if [[ -z "${JAVA_HOME:-}" && -x "$studio/bin/javac" ]]; then export JAVA_HOME="$studio"; fi
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
mkdir -p build/test
javac -encoding UTF-8 -d build/test src/org/stillphone/preview/Prompts.java tests/PromptTest.java
java -cp build/test org.stillphone.preview.PromptTest
