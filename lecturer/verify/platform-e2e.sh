#!/usr/bin/env bash
# End-to-end check of the lecture platform: a pull request in Gitea reaches Jenkins through a
# webhook and the Jenkinsfile builds, trains, gates and deploys it. Usage: platform-e2e.sh [REPO_DIR]
# Leaves the platform and the deployed stack running (that is the state the lecture ends in).
set -uo pipefail
cd "${1:-.}" || exit 1
log_dir=$(mkdir -p "${LOG_DIR:-logs}" && cd "${LOG_DIR:-logs}" && pwd)
gitea_url=http://localhost:3000
jenkins_url=http://localhost:8080
branch=e2e-$(date +%s)
failed=0

step() { printf '\n=== [%s] %s ===\n' "$(date +%T)" "$*"; }
pass() { echo "PASS: $*"; }
fail() { echo "FAIL: $*"; failed=1; }
die() { fail "$*"; exit 1; }
check() { # $1 description, rest: command that must succeed
    local what=$1; shift
    if "$@"; then pass "$what"; else fail "$what"; fi
}
jenkins() { curl -fsSg -u "$GITEA_ADMIN_USER:$GITEA_ADMIN_PASSWORD" "$jenkins_url/$1"; }
gitea_api() { curl -fsS -H "Authorization: token $GITEA_TOKEN" -H 'Content-Type: application/json' "$@"; }
scan_jenkins() { # POST needs a CSRF crumb bound to the session cookie
    local jar crumb
    jar=$(mktemp)
    crumb=$(curl -fsS -c "$jar" -u "$GITEA_ADMIN_USER:$GITEA_ADMIN_PASSWORD" "$jenkins_url/crumbIssuer/api/json" |
        jq -r '.crumbRequestField + ":" + .crumb')
    curl -fsS -b "$jar" -u "$GITEA_ADMIN_USER:$GITEA_ADMIN_PASSWORD" -H "$crumb" -X POST \
        "$jenkins_url/job/incident-triage/build?delay=0"
    rm -f "$jar"
}
wait_for() { # $1 description, $2 seconds, rest: command
    local what=$1 limit=$2 start=$SECONDS; shift 2
    until "$@" > /dev/null 2>&1; do
        [ $((SECONDS - start)) -lt "$limit" ] || return 1
        echo "  waiting for $what ($((SECONDS - start))s)"; sleep 10
    done
}

# shellcheck disable=SC2329 # invoked by trap
collect() {
    step "Collecting logs into $log_dir"
    docker logs gitea > "$log_dir/gitea.log" 2>&1
    docker logs jenkins > "$log_dir/jenkins.log" 2>&1
    [ -n "${GITEA_ADMIN_USER:-}" ] && jenkins job/incident-triage/indexing/consoleText > "$log_dir/jenkins-indexing.log" 2>&1
    docker compose -p incident-triage ps -a > "$log_dir/app-stack.log" 2>&1
    docker compose -p incident-triage logs --no-color >> "$log_dir/app-stack.log" 2>&1
    ls /opt/mlops/models > "$log_dir/models.txt" 2>&1
    if [ "$failed" -eq 0 ]; then echo "RESULT: PASS"; else echo "RESULT: FAIL"; fi
}
trap collect EXIT

step "Start Gitea"
(cd platform && docker compose up -d gitea) || die "gitea container"

step "Bootstrap Gitea, starting where a failed first push left off: user and EMPTY repository exist"
wait_for "Gitea" 120 curl -fs "$gitea_url/api/healthz" || die "Gitea did not come up"
docker exec -u git gitea gitea admin user create --admin --username ci-admin --email ci-admin@example.com \
    --password "$(openssl rand -hex 12)" --must-change-password=false || die "pre-creating the user"
pre_token=$(docker exec -u git gitea gitea admin user generate-access-token --username ci-admin \
    --token-name pre-bootstrap --scopes all --raw) || die "pre-creating a token"
curl -fsS -o /dev/null -H "Authorization: token $pre_token" -H 'Content-Type: application/json' \
    -d '{"name":"incident-triage","default_branch":"main"}' "$gitea_url/api/v1/user/repos" ||
    die "pre-creating the empty repository"
platform/bootstrap.sh || die "bootstrap.sh"
set -a
# shellcheck source=/dev/null
. platform/.env
set +a
repo_api=$gitea_url/api/v1/repos/$GITEA_ADMIN_USER/incident-triage
main_sha() { gitea_api "$repo_api/branches/main" | jq -r .commit.id; }
main_is_head() { [ "$(main_sha)" = "$(git rev-parse HEAD)" ]; }
# Gitea indexes a pushed branch asynchronously (HTTP 500 for a moment): allow it a minute
check "bootstrap pushed into the empty repository: main is the local HEAD" wait_for "main in Gitea" 60 main_is_head

step "Start Jenkins (image build installs the plugins)"
(cd platform && docker compose up -d --build jenkins) || die "jenkins container"
wait_for "Jenkins" 600 jenkins api/json || die "Jenkins did not come up"
wait_for "job incident-triage" 300 jenkins job/incident-triage/api/json || die "Job DSL did not create the job"
pass "Jenkins is up and the multibranch job exists"
# Jenkins registers the repository webhook itself (manageHooks); the PR event depends on it
if wait_for "webhook in Gitea" 300 sh -c "curl -fsS -H 'Authorization: token $GITEA_TOKEN' $repo_api/hooks | jq -e 'length > 0'"; then
    pass "Jenkins registered a webhook in Gitea"
else
    fail "no webhook in Gitea (see jenkins.log and jenkins-indexing.log)"
fi

step "Open a pull request with a harmless data change"
git switch -c "$branch" || die "git switch"
echo 'DATABASE,Connection pool of the billing database is exhausted during the nightly batch.' \
    >> ai-service/data/train.csv
git add ai-service/data/train.csv
git -c user.name=e2e -c user.email=e2e@example.com commit -qm "e2e: add a training example" || die "git commit"
auth=$(printf '%s:%s' "$GITEA_ADMIN_USER" "$GITEA_TOKEN" | base64 | tr -d '\n')
git -c http.extraHeader="Authorization: Basic $auth" push gitea "$branch" || die "git push to Gitea"
pr=$(gitea_api -X POST -d "{\"title\":\"e2e $branch\",\"head\":\"$branch\",\"base\":\"main\"}" "$repo_api/pulls" |
    jq -r .number) || die "creating the pull request"
echo "Pull request #$pr opened"
pr_job=job/incident-triage/job/PR-$pr

# $1 build number: waits up to 60 min, sets $result, saves console, timestamps and stage times
wait_build() {
    local n=$1 start=$SECONDS
    result=""
    while [ $((SECONDS - start)) -lt 3600 ]; do
        result=$(jenkins "$pr_job/$n/api/json?tree=building,result" 2> /dev/null |
            jq -r 'if .building then "BUILDING" else .result end') || result=""
        echo "  [$(date +%T)] PR-$pr #$n: ${result:-not started}"
        case $result in SUCCESS | FAILURE | ABORTED | UNSTABLE | NOT_BUILT) break ;; esac
        if [ -z "$result" ] && [ -z "${scanned:-}" ] && [ $((SECONDS - start)) -ge 300 ]; then
            fail "the webhook did not start build #$n within 5 min; triggering a scan to go on"
            scan_jenkins; scanned=1
        fi
        sleep 30
    done
    jenkins "$pr_job/$n/consoleText" > "$log_dir/jenkins-PR-$pr-$n.log" 2>&1
    # Elapsed time per console line (Timestamper), then the stage boundaries only
    jenkins "$pr_job/$n/timestamps/?elapsed=HH:mm:ss&appendLog" > "$log_dir/jenkins-PR-$pr-$n-elapsed.log" 2>&1
    echo "----- PR-$pr #$n console log -----"; cat "$log_dir/jenkins-PR-$pr-$n.log"; echo "----- end -----"
    echo "Stage durations of PR-$pr #$n (first to last timestamped line of each stage):"
    awk 'function sec(t, a) { split(t, a, ":"); return a[1] * 3600 + a[2] * 60 + a[3] }
        /\[Pipeline\] \{ \(/ { st = $0; sub(/.*\{ \(/, "", st); sub(/\).*/, "", st); order[++k] = st; next }
        /^[0-9][0-9]:[0-9][0-9]:[0-9][0-9]/ && st != "" { if (!(st in first)) first[st] = sec($1); last[st] = sec($1) }
        END { for (i = 1; i <= k; i++) if (order[i] in first)
                  printf "  %-30s %4ds (starts at +%ds)\n", order[i], last[order[i]] - first[order[i]], first[order[i]] }' \
        "$log_dir/jenkins-PR-$pr-$n-elapsed.log" | tee "$log_dir/jenkins-PR-$pr-$n-stages.txt"
    jenkins "$pr_job/$n/api/json?tree=duration,actions[causes[_class,shortDescription]]" |
        tee "$log_dir/jenkins-PR-$pr-$n-build.json" | jq -c '{durationSec: (.duration / 1000), causes: [.actions[].causes[]?]}'
}
# $1 build number: true when the build was started by an SCM event (the webhook), not by indexing
by_webhook() {
    jq -e '[.actions[].causes[]?._class] | index("jenkins.branch.BranchEventCause")' \
        "$log_dir/jenkins-PR-$pr-$1-build.json" > /dev/null
}

step "Wait for Jenkins build PR-$pr #1 (up to 60 min)"
wait_build 1

step "Assertions"
check "Jenkins build #1 result is SUCCESS (got: ${result:-never started})" [ "$result" = SUCCESS ]
check "build #1 was started by the webhook (BranchEventCause, not indexing)" by_webhook 1
model_dir=$(find /opt/mlops/models -maxdepth 1 -name "PR-$pr-*" 2> /dev/null | sort | head -n 1)
check "model files in ${model_dir:-/opt/mlops/models/PR-$pr-?}: $(ls "${model_dir:-/nonexistent}" 2> /dev/null | tr '\n' ' ')" \
    test -s "$model_dir/metrics.json" -a -s "$model_dir/vector-store.json"
[ -s "${model_dir:-/nonexistent}/metrics.json" ] && jq -c '{modelVersion, accuracy}' "$model_dir/metrics.json"
check "deployed frontend answers on 8090" curl -fsS -o /dev/null http://localhost:8090/
check "deployed frontend proxies /api on 8090" curl -fsS -o /dev/null http://localhost:8090/api/model
check "deployed backend answers on 8081" curl -fsS -o /dev/null http://localhost:8081/api/model
check "deployed ai-service is healthy on 8082" curl -fsS -o /dev/null http://localhost:8082/actuator/health
delivered=$(docker exec -u git gitea sqlite3 /data/gitea/gitea.db \
    'SELECT count(*) FROM hook_task WHERE is_delivered = 1 AND is_succeed = 1;' 2>&1)
check "Gitea recorded a successful webhook delivery (count: $delivered)" [ "$delivered" -gt 0 ] 2> /dev/null

[ "$result" = SUCCESS ] || exit 1   # a second build only makes sense after a green first one

step "Second push to the same pull request: warm caches, webhook again"
echo 'NETWORK,Packet loss between the two availability zones spikes every few minutes.' \
    >> ai-service/data/train.csv
git -c user.name=e2e -c user.email=e2e@example.com commit -qam "e2e: second training example" || die "git commit"
git -c http.extraHeader="Authorization: Basic $auth" push gitea "$branch" || die "git push to Gitea"
wait_build 2
check "Jenkins build #2 result is SUCCESS (got: ${result:-never started})" [ "$result" = SUCCESS ]
check "build #2 was started by the webhook" by_webhook 2
check "deployed model is PR-$pr-2" sh -c "curl -fsS http://localhost:8081/api/model | jq -e '.modelVersion == \"PR-$pr-2\"'"

step "Gitea Actions are off: no action runs, no pending status on the pull request head"
runs=$(docker exec -u git gitea sqlite3 /data/gitea/gitea.db 'SELECT count(*) FROM action_run;' 2>&1)
check "no Gitea Actions runs (count: $runs)" [ "$runs" = 0 ]
combined=$(gitea_api "$repo_api/commits/$(git rev-parse HEAD)/status")
echo "$combined" | jq -c '[.statuses[] | {context, status: (.status // .state)}]'
check "only finished statuses on the PR head" \
    jq -e '[.statuses[] | .status // .state] | length > 0 and all(. != "pending")' <<< "$combined"

step "bootstrap.sh re-runs: never overwrites main, the password in .env always works"
gitea_login() { curl -fsS -o /dev/null -u "$GITEA_ADMIN_USER:$1" "$gitea_url/api/v1/user"; }
# Like a fresh shell: nothing from this script's environment, only what bootstrap.sh reads itself
bootstrap_clean() { env -u GITEA_ADMIN_USER -u GITEA_ADMIN_PASSWORD -u GITEA_TOKEN -u DOCKER_GID platform/bootstrap.sh; }
main_before=$(main_sha)
bootstrap_clean > "$log_dir/bootstrap-rerun.log" 2>&1 || fail "bootstrap.sh re-run with .env"
check "re-run with .env: main unchanged" [ "$(main_sha)" = "$main_before" ]
check "re-run with .env: the password still logs in" gitea_login "$GITEA_ADMIN_PASSWORD"
mv platform/.env "$(mktemp -d)/"   # outside the published logs
bootstrap_clean >> "$log_dir/bootstrap-rerun.log" 2>&1 || fail "bootstrap.sh re-run without .env"
new_password=$(sed -n 's/^GITEA_ADMIN_PASSWORD=//p' platform/.env)
check "re-run without .env: a new password was set" [ "$new_password" != "$GITEA_ADMIN_PASSWORD" ]
check "re-run without .env: the old password no longer logs in" sh -c "! curl -fsS -o /dev/null -u '$GITEA_ADMIN_USER:$GITEA_ADMIN_PASSWORD' $gitea_url/api/v1/user"
check "re-run without .env: main unchanged" [ "$(main_sha)" = "$main_before" ]
check "re-run without .env: the new password logs in" gitea_login "$new_password"

exit "$failed"
