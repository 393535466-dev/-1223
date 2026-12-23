#!/bin/bash
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/amazon-corretto-17.jdk/Contents/Home"
cd ../jinbooks/jinbooks
sh gradlew :jinbooks-web:bootJar
