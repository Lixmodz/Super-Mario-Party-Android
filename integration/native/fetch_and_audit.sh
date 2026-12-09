#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
LOCK="$ROOT/integration/native/upstream.lock"
WORK="${1:-$ROOT/.work/peanuts-native}"
REPO="$(sed -n 's/^UPSTREAM_REPOSITORY=//p' "$LOCK")"
COMMIT="$(sed -n 's/^UPSTREAM_COMMIT=//p' "$LOCK")"
VERSION="$(sed -n 's/^UPSTREAM_VERSION=//p' "$LOCK")"

[[ -n "$REPO" && -n "$COMMIT" && -n "$VERSION" ]] || { echo "Invalid upstream.lock" >&2; exit 2; }
mkdir -p "$(dirname "$WORK")"
if [[ ! -d "$WORK/.git" ]]; then
  git clone --filter=blob:none "$REPO" "$WORK"
fi
git -C "$WORK" fetch --depth 1 origin "$COMMIT"
git -C "$WORK" checkout --detach FETCH_HEAD
ACTUAL="$(git -C "$WORK" rev-parse HEAD)"
[[ "$ACTUAL" == "$COMMIT" ]] || { echo "Pinned commit mismatch: $ACTUAL" >&2; exit 3; }

# Required source units for the two-engine integration. Fail closed if upstream moves them.
required=(
  LICENSE
  android/README.md
  android/app/build.gradle
  android/host/CMakeLists.txt
  android/ondevice/build.sh
  android/ONDEVICE.md
  scripts/pack_android.py
  scripts/pack_dump.py
  dm/tools/patch_nso.py
  dm/gfx/tools/vk_android_build.py
  dm/games
)
for item in "${required[@]}"; do
  [[ -e "$WORK/$item" ]] || { echo "Missing upstream component: $item" >&2; exit 4; }
done

grep -q 'GPL-3.0-or-later' "$WORK/android/README.md"
grep -q 'draws are not on Vulkan yet' "$WORK/android/README.md"
printf 'UPSTREAM_AUDIT_OK version=%s commit=%s\n' "$VERSION" "$ACTUAL"
printf 'ANDROID_APP=%s\n' "$WORK/android/app"
printf 'ANDROID_HOST=%s\n' "$WORK/android/host"
printf 'ONDEVICE_PACKER=%s\n' "$WORK/android/ondevice"
printf 'PACKER=%s\n' "$WORK/scripts/pack_android.py"
printf 'PROFILES=%s\n' "$WORK/dm/games"
