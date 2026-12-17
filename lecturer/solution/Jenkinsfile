// CI/CD/CT for Incident Triage. Jenkins drives the HOST Docker daemon through the mounted socket,
// so every path in `docker run -v` and in compose is a host path.
// Lecture shortcut: the head of an unmerged pull request is deployed to the only environment and
// main is never built. In production the PR is only gated; deployments come from main.
pipeline {
    agent any
    options {
        timestamps()
        disableConcurrentBuilds()   // one build at a time per pull request (each PR is its own job)
        timeout(time: 60, unit: 'MINUTES')
    }
    environment {
        TAG = "${BRANCH_NAME}-${BUILD_NUMBER}"    // one tag for all artifacts of this build
        MODEL_DIR = "/opt/mlops/models/${TAG}"    // same path on the host and in Jenkins
        MIN_ACCURACY = '0.90'
        BUILDKIT_PROGRESS = 'plain'               // full build and test output in the log
    }
    stages {
        stage('CI') {
            steps {
                // Test target first; the final image reuses its cached build stage (build once)
                sh '''
                    for svc in backend ai-service; do
                        docker build --target test "$svc"
                        docker build -t "incident-triage/$svc:$TAG" "$svc"
                    done
                    docker build -t "incident-triage/frontend:$TAG" frontend
                '''
            }
        }
        stage('CT') {
            steps {
                // Docker creates $MODEL_DIR owned by root: step 1 gives it to the app user,
                // step 2 trains as that user. Downloads stay in the triage-cache volume.
                sh '''
                    docker run --rm --user 0 --entrypoint install -v "$MODEL_DIR:/model" \
                        "incident-triage/ai-service:$TAG" -d -o app -g app /model
                    docker run --rm -v "$MODEL_DIR:/model" -v triage-cache:/cache \
                        -e TRIAGE_MODEL_VERSION="$TAG" \
                        "incident-triage/ai-service:$TAG" train
                '''
            }
        }
        stage('Quality gate') {
            steps {
                sh '''
                    cat "$MODEL_DIR/metrics.json"; echo
                    jq -e --argjson min "$MIN_ACCURACY" '.accuracy >= $min' "$MODEL_DIR/metrics.json" > /dev/null || {
                        echo "Quality gate FAILED: accuracy is below $MIN_ACCURACY, not deploying"; exit 1; }
                '''
            }
        }
        stage('CD') {
            steps {
                // TAG and MODEL_DIR come from the environment; --wait blocks until all are healthy.
                // From here the new version is live: a red build now is an outage, with no automatic
                // rollback (the previous tag's images and model directory are still there).
                sh 'docker compose -f compose.yaml up -d --wait'
            }
        }
        stage('Smoke test') {
            steps {
                // Inside the compose network, through nginx: frontend -> backend -> ai-service
                sh '''
                    api() { docker compose -f compose.yaml exec -T frontend curl -fsS "$@"; }
                    incident=$(api -X POST -H 'Content-Type: application/json' \
                        -d '{"title":"Replica lag","description":"The read replica of the orders database is twenty minutes behind the primary"}' \
                        http://127.0.0.1:8080/api/incidents)
                    model=$(api http://127.0.0.1:8080/api/model)
                    echo "$incident"; echo "$model"
                    echo "$incident" | jq -e '.category != "UNCLASSIFIED"' > /dev/null || {
                        echo "Smoke test FAILED: the incident was not classified"; exit 1; }
                    echo "$model" | jq -e --arg tag "$TAG" '.modelVersion == $tag' > /dev/null || {
                        echo "Smoke test FAILED: the deployed model is not $TAG"; exit 1; }
                '''
            }
        }
    }
}
