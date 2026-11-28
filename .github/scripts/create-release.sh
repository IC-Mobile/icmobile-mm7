#!/usr/bin/env bash
# Tags the current commit as v<version> and creates a GitHub Release with generated notes.
#
# Usage: create-release.sh <version>
# Needs: GH_TOKEN (contents: write), GITHUB_SHA
set -euo pipefail

TAG="v$1"

git tag "$TAG" "$GITHUB_SHA"
git push origin "$TAG"
gh release create "$TAG" --title "$TAG" --generate-notes
