#!/usr/bin/env bash
# Build, verify and publish a Tonal release to GitHub Releases.
# Usage: scripts/release.sh [--skip-build] [--skip-tests]
# Reads versionName/versionCode from app/build.gradle.kts, publishes release-notes/v<version>.md
# with tonal-<version>.apk attached, and appends the APK size + SHA-256.
set -euo pipefail
cd "$(dirname "$0")/.."

REPO="${REPO:-reewaaz/tonal}"
SKIP_BUILD=0
SKIP_TESTS=0
for arg in "$@"; do
  case "$arg" in
    --skip-build) SKIP_BUILD=1 ;;
    --skip-tests) SKIP_TESTS=1 ;;
    *) echo "Unknown option: $arg" >&2; exit 2 ;;
  esac
done

VERSION=$(grep -m1 'versionName = ' app/build.gradle.kts | sed -E 's/.*"([^"]+)".*/\1/')
VERSION_CODE=$(grep -m1 'versionCode = ' app/build.gradle.kts | sed -E 's/[^0-9]*([0-9]+).*/\1/')
TAG="v$VERSION"
ASSET="tonal-$VERSION.apk"
echo "Tonal $VERSION (versionCode $VERSION_CODE) -> $REPO $TAG"

if [ "$SKIP_BUILD" -eq 0 ]; then
  TASKS=":app:assembleRelease"
  if [ "$SKIP_TESTS" -eq 0 ]; then
    TASKS=":app:testDebugUnitTest :app:lintDebug $TASKS"
  fi
  # shellcheck disable=SC2086
  ./gradlew $TASKS
fi

APK="app/build/outputs/apk/release/app-release.apk"
[ -f "$APK" ] || { echo "Release APK not found at $APK. Run without --skip-build first." >&2; exit 1; }
if [ ! -f keystore.properties ] && [ -z "${TONAL_KEYSTORE:-}" ]; then
  echo "No release keystore configured. Create keystore.properties or set TONAL_KEYSTORE* so updates stay installable." >&2
  exit 1
fi

STAGE=$(mktemp -d)
trap 'rm -rf "$STAGE"' EXIT
cp "$APK" "$STAGE/$ASSET"
SHA=$(sha256sum "$STAGE/$ASSET" | cut -d ' ' -f 1)
SIZE=$(stat -c%s "$STAGE/$ASSET")
COMMIT=$(git rev-parse --short HEAD 2>/dev/null || echo local)

NOTES="release-notes/$TAG.md"
BODY="$STAGE/release-body.md"
if [ -f "$NOTES" ]; then
  # Replace any previous auto-generated footer instead of duplicating it.
  sed -E '/^---$/{N;/APK: /,$d;}' "$NOTES" > "$BODY"
else
  printf 'Tonal %s\n\nBuilt from commit %s.\n' "$VERSION" "$COMMIT" > "$BODY"
fi
{
  printf '\n\n---\nAPK: `%s`\nSize: %s bytes\nSHA-256: `%s`\nBuilt from commit %s.\n' "$ASSET" "$SIZE" "$SHA" "$COMMIT"
} >> "$BODY"

if gh release view "$TAG" --repo "$REPO" >/dev/null 2>&1; then
  echo "Release $TAG exists; replacing APK and notes."
  gh release upload "$TAG" "$STAGE/$ASSET" --repo "$REPO" --clobber
  gh release edit "$TAG" --repo "$REPO" --notes-file "$BODY" --latest
else
  gh release create "$TAG" "$STAGE/$ASSET" --repo "$REPO" --title "Tonal $VERSION" --notes-file "$BODY" --latest
fi

echo
echo "Published $TAG : https://github.com/$REPO/releases/tag/$TAG"
echo "APK     : $ASSET ($SIZE bytes)"
echo "SHA-256 : $SHA"
