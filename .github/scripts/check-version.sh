#!/usr/bin/env bash
# Reads <version> from pom.xml and checks it against released tags (vX.Y.Z).
#
# Usage: check-version.sh <github event name>
#   pull_request : fail if the version is already released or not higher than the latest release
#   other events : just report whether it is already released
#
# Writes to $GITHUB_OUTPUT:
#   version=X.Y.Z
#   released=true|false
set -euo pipefail

EVENT="${1:-push}"

VERSION=$(mvn -B -q help:evaluate -Dexpression=project.version -DforceStdout)
echo "pom version: $VERSION"

if ! [[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "::error file=pom.xml::<version> must be a release version like 1.2.3 (got '$VERSION')"
  exit 1
fi

LATEST=$(git tag -l 'v[0-9]*.[0-9]*.[0-9]*' | sed 's/^v//' | sort -V | tail -n1)
echo "latest release: ${LATEST:-none}"

RELEASED=false
if git rev-parse -q --verify "refs/tags/v$VERSION" >/dev/null; then
  RELEASED=true
fi

if [ "$EVENT" = "pull_request" ]; then
  if [ "$RELEASED" = true ]; then
    echo "::error file=pom.xml::Version $VERSION is already released. Bump <version> in pom.xml."
    exit 1
  fi
  if [ -n "$LATEST" ] && [ "$(printf '%s\n%s\n' "$LATEST" "$VERSION" | sort -V | tail -n1)" != "$VERSION" ]; then
    echo "::error file=pom.xml::Version $VERSION must be higher than latest release $LATEST."
    exit 1
  fi
fi

echo "version=$VERSION" >> "${GITHUB_OUTPUT:-/dev/null}"
echo "released=$RELEASED" >> "${GITHUB_OUTPUT:-/dev/null}"
