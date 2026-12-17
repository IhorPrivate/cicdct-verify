#!/usr/bin/env bash
# Prepares Gitea for Jenkins: admin user, API token, repository, first push, platform/.env.
# Safe to re-run: the password in .env always works, an existing repository is never overwritten.
# Order: docker compose up -d gitea -> ./bootstrap.sh -> docker compose up -d --build jenkins
set -euo pipefail
cd "$(dirname "$0")"

GITEA_URL=http://localhost:3000
REPO=incident-triage
# Re-runs keep the user, password and token from the previous run
# shellcheck source=/dev/null
if [ -f .env ]; then set -a; . ./.env; set +a; fi
ADMIN_USER=${GITEA_ADMIN_USER:-ci-admin}
ADMIN_PASSWORD=${GITEA_ADMIN_PASSWORD:-$(openssl rand -hex 12)}
TOKEN=${GITEA_TOKEN:-}

gitea() { docker exec -u git gitea gitea "$@"; }
api() { curl -fsS -H "Authorization: token $TOKEN" -H 'Content-Type: application/json' "$@"; }

echo "Waiting for Gitea at $GITEA_URL ..."
for _ in $(seq 60); do curl -fs "$GITEA_URL/api/healthz" > /dev/null && break; sleep 2; done
curl -fsS "$GITEA_URL/api/healthz" > /dev/null

if gitea admin user list | awk 'NR > 1 { print $2 }' | grep -qx "$ADMIN_USER"; then
    echo "User $ADMIN_USER exists, setting the password from .env (or a new one)"
    gitea admin user change-password --username "$ADMIN_USER" --password "$ADMIN_PASSWORD" \
        --must-change-password=false
else
    gitea admin user create --admin --username "$ADMIN_USER" --password "$ADMIN_PASSWORD" \
        --email "$ADMIN_USER@example.com" --must-change-password=false
fi

# A token for machines (Jenkins, this script). It has ALL scopes: acceptable on a lecture stand only
if [ -z "$TOKEN" ] || ! api "$GITEA_URL/api/v1/user" > /dev/null 2>&1; then
    TOKEN=$(gitea admin user generate-access-token --username "$ADMIN_USER" \
        --token-name "jenkins-$(date +%s)" --scopes all --raw)
fi

status=$(curl -s -o /dev/null -w '%{http_code}' -X POST -H "Authorization: token $TOKEN" \
    -H 'Content-Type: application/json' -d "{\"name\":\"$REPO\",\"default_branch\":\"main\"}" \
    "$GITEA_URL/api/v1/user/repos")
case $status in
    201) echo "Repository $ADMIN_USER/$REPO created" ;;
    409) echo "Repository $ADMIN_USER/$REPO exists" ;;
    *) echo "Creating the repository failed: HTTP $status" >&2; exit 1 ;;
esac

# The remote URL carries no secret; the token travels in a header for the first push only.
# Push only into an EMPTY repository: a failed first push is retried, a used main is never touched.
git remote add gitea "$GITEA_URL/$ADMIN_USER/$REPO.git" 2> /dev/null ||
    git remote set-url gitea "$GITEA_URL/$ADMIN_USER/$REPO.git"
if api "$GITEA_URL/api/v1/repos/$ADMIN_USER/$REPO" | jq -e '.empty' > /dev/null; then
    auth=$(printf '%s:%s' "$ADMIN_USER" "$TOKEN" | base64 | tr -d '\n')
    git -c http.extraHeader="Authorization: Basic $auth" push gitea HEAD:refs/heads/main
fi

# The socket's group as containers see it (also right on Docker Desktop); the Gitea image is local
docker_gid=$(docker run --rm --entrypoint stat -v /var/run/docker.sock:/var/run/docker.sock \
    "$(docker inspect -f '{{.Config.Image}}' gitea)" -c %g /var/run/docker.sock)

umask 077
cat > .env << ENV
GITEA_ADMIN_USER=$ADMIN_USER
GITEA_ADMIN_PASSWORD=$ADMIN_PASSWORD
GITEA_TOKEN=$TOKEN
DOCKER_GID=$docker_gid
ENV
echo "Done. Gitea and Jenkins login: $ADMIN_USER / $ADMIN_PASSWORD (saved in platform/.env)"
