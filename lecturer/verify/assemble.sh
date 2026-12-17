#!/usr/bin/env bash
# Builds the repository the harness pushes: starter + solution overlay + verify workflows/scripts.
# Usage: assemble.sh SRC_REPO SOLUTION_DIR OUT_DIR
set -euo pipefail
[ $# -eq 3 ] || { echo "usage: $0 SRC_REPO SOLUTION_DIR OUT_DIR" >&2; exit 2; }
src=$1 solution=$2 out=$3
here=$(cd "$(dirname "$0")" && pwd)

mkdir -p "$out"
# Starter without local build output, then the solution on top (same layout as the repo root).
# Anchored excludes: an unanchored "model" would also drop the Java packages named model.
tar -C "$src" --exclude=.git --exclude=node_modules --anchored --exclude=./backend/target \
    --exclude=./ai-service/target --exclude=./ai-service/model --exclude=./frontend/dist \
    -cf - . | tar -C "$out" -xf -
for p in ai-service/src/main/java/com/example/triage/ai/model backend/src/main/java/com/example/triage/backend/model; do
    [ -d "$out/$p" ] || { echo "missing $p after copy" >&2; exit 1; }
done
cp -a "$solution/." "$out/"

mkdir -p "$out/.github/workflows" "$out/.github/verify"
cp "$here"/workflows/*.yaml "$out/.github/workflows/"
cp "$here/verify.sh" "$here/platform-e2e.sh" "$out/.github/verify/"
chmod +x "$out/.github/verify/"*.sh "$out/platform/bootstrap.sh"

# The harness pushes to main: ci.yaml must run on that push
grep -A1 '^  push:' "$out/.github/workflows/ci.yaml" | grep -q 'branches: \[main\]' ||
    { echo "ci.yaml has no push trigger for main" >&2; exit 1; }
echo "Assembled $out"
