#!/usr/bin/env bash
# Runs the Jenkinsfile stages without Jenkins (CI -> CT -> gate -> CD -> smoke), then proves that
# a model trained on corrupted labels is stopped by the gate. Usage: verify.sh [REPO_DIR]
set -uo pipefail
cd "${1:-.}" || exit 1

export TAG=${TAG:-verify-1} MIN_ACCURACY=${MIN_ACCURACY:-0.90} BUILDKIT_PROGRESS=plain
MODELS_ROOT=${MODELS_ROOT:-/opt/mlops/models}
export MODEL_DIR=$MODELS_ROOT/$TAG
BAD_TAG=$TAG-bad
BAD_DIR=$MODELS_ROOT/$BAD_TAG
failed=0

step() { printf '\n=== [%s] %s ===\n' "$(date +%T)" "$*"; }
pass() { echo "PASS: $*"; }
fail() { echo "FAIL: $*"; failed=1; }
die() { fail "$*"; exit 1; }
check() { # $1 description, rest: command that must succeed
    local what=$1; shift
    if "$@"; then pass "$what"; else fail "$what"; fi
}

# Same commands as the Jenkinsfile stages
ct() { # $1 tag, $2 model dir
    docker run --rm --user 0 --entrypoint install -v "$2:/model" \
        "incident-triage/ai-service:$1" -d -o app -g app /model &&
        docker run --rm -v "$2:/model" -v triage-cache:/cache \
            -e TRIAGE_MODEL_VERSION="$1" "incident-triage/ai-service:$1" train
}
gate() { # $1 model dir
    cat "$1/metrics.json" && echo &&
        jq -e --argjson min "$MIN_ACCURACY" '.accuracy >= $min' "$1/metrics.json" > /dev/null
}
api() { docker compose -f compose.yaml exec -T frontend curl -fsS "$@"; }

# shellcheck disable=SC2329 # invoked by trap
cleanup() {
    step "Cleanup"
    if [ "$failed" -ne 0 ]; then
        docker compose -f compose.yaml ps -a
        docker compose -f compose.yaml logs --no-color --tail 200
    fi
    docker compose -f compose.yaml down --remove-orphans
    # Model dirs sit in a root-owned tree: remove them through Docker as well
    docker run --rm --user 0 --entrypoint rm -v "$MODELS_ROOT:/models" \
        "incident-triage/ai-service:$TAG" -rf "/models/$TAG" "/models/$BAD_TAG" 2> /dev/null
    docker image rm "incident-triage/ai-service:$BAD_TAG" > /dev/null 2>&1
    [ -n "${bad_ctx:-}" ] && rm -rf "$bad_ctx"
    if [ "$failed" -eq 0 ]; then echo "RESULT: PASS"; else echo "RESULT: FAIL"; fi
}

step "Prerequisites"
for cmd in docker jq; do command -v "$cmd" > /dev/null || { echo "FAIL: $cmd is not installed"; exit 1; }; done
docker compose version > /dev/null 2>&1 || { echo "FAIL: docker compose plugin is missing"; exit 1; }
docker info > /dev/null 2>&1 || { echo "FAIL: cannot talk to the Docker daemon"; exit 1; }
pass "docker, compose and jq are available"
trap cleanup EXIT

step "CI: test targets and images (TAG=$TAG)"
for svc in backend ai-service; do
    docker build --target test "$svc" || die "tests of $svc"
    docker build -t "incident-triage/$svc:$TAG" "$svc" || die "image of $svc"
done
docker build -t "incident-triage/frontend:$TAG" frontend || die "image of frontend"
pass "tests green, three images tagged $TAG"

step "CT: train into $MODEL_DIR"
ct "$TAG" "$MODEL_DIR" || die "training"
pass "model trained"

step "Quality gate (accuracy >= $MIN_ACCURACY)"
gate "$MODEL_DIR" || die "quality gate rejected the model"
pass "quality gate"

step "CD: compose up --wait"
docker compose -f compose.yaml up -d --wait || die "deployment did not become healthy"
pass "stack healthy"

step "Smoke test"
incident=$(api -X POST -H 'Content-Type: application/json' \
    -d '{"title":"Replica lag","description":"The read replica of the orders database is twenty minutes behind the primary"}' \
    http://127.0.0.1:8080/api/incidents) || die "POST /api/incidents"
model=$(api http://127.0.0.1:8080/api/model) || die "GET /api/model"
echo "$incident"; echo "$model"
check "incident is classified" jq -e '.category != "UNCLASSIFIED"' <<< "$incident"
# shellcheck disable=SC2016 # $tag is a jq variable
check "deployed model is $TAG" jq -e --arg tag "$TAG" '.modelVersion == $tag' <<< "$model"

step "Negative path: corrupted labels must fail the gate"
# Work on a copy, never on the working tree
bad_ctx=$(mktemp -d)
cp -a ai-service/. "$bad_ctx/"
sed -i 's/^DATABASE,/NETWORK,/' "$bad_ctx/data/train.csv"
docker build -t "incident-triage/ai-service:$BAD_TAG" "$bad_ctx" || die "image with corrupted data"
ct "$BAD_TAG" "$BAD_DIR" || die "training on corrupted data"
[ -f "$BAD_DIR/metrics.json" ] || die "no metrics.json for the corrupted model"
if gate "$BAD_DIR"; then fail "gate accepted the corrupted model"; else pass "gate rejected the corrupted model"; fi

exit "$failed"
