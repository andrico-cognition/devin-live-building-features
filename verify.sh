#!/usr/bin/env bash
# Runs every check CI runs. Must pass before a pull request is opened.
set -euo pipefail
cd "$(dirname "$0")"

echo "== Backend: build, tests, 80% line coverage =="
./mvnw -B verify

echo "== Frontend: tests, 80% line coverage, production build =="
cd frontend
npm ci --no-audit --no-fund
npm test
npm run build
