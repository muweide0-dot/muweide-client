#!/usr/bin/env bash
# Builds the DEV client jars: they include the unreleased features from src/dev and are versioned "<version>-dev".
# Production builds (build-and-deploy.sh, releases) never contain src/dev. The QRX_ Client Tester launcher (CI tag tester-<v>)
# bundles these jars, keeps its own data folder (~/.qrx-client-dev) and updates itself from the QRX_ server.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
./gradlew :1.21.11:build :26.1:build :26.2:build :26.3:build :26.4:build -PqrxDev=true -q --console=plain
echo "Dev client jars: $(ls versions/*/build/libs/qrx-client-*-dev+*.jar | grep -v sources | tr '\n' ' ')"
