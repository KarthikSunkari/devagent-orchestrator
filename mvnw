#!/bin/sh
set -eu

if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi

if command -v docker >/dev/null 2>&1; then
  exec docker run --rm \
    --user "$(id -u):$(id -g)" \
    --volume "$PWD:/workspace" \
    --volume devagent-maven-cache:/var/maven/.m2 \
    --workdir /workspace \
    --env MAVEN_CONFIG=/var/maven/.m2 \
    maven:3.9.11-eclipse-temurin-17 mvn "$@"
fi

echo "Maven 3.6.3+ or Docker is required." >&2
exit 1

