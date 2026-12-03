#!/bin/bash
# Builds both jars and copies them to shadowpet/dist/.
#   Forge 1.20.1 needs JDK 17, Forge 1.21.1 needs JDK 21 (Gradle finds them through its toolchains).
set -e
cd "$(dirname "$0")/.."
mkdir -p dist
(cd forge-1.20.1 && gradle build)
(cd forge-1.21.1 && gradle build)
cp forge-1.20.1/build/libs/shadowpet-1.20.1-forge-*.jar dist/
cp forge-1.21.1/build/libs/shadowpet-1.21.1-forge-*.jar dist/
ls -la dist
