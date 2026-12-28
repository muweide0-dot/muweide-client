#!/bin/bash
# Builds the 1.21.11 dev jar and puts it into the hidden test side (~/.cache/qrx-bench/rival/ours-vk1211)
cd "$(dirname "$0")/../.." || exit 1
timeout 590 ./gradlew :1.21.11:build -PqrxDev=true -PtesterVersion=1.6.1.90 -q --no-parallel --max-workers=2 -x test 2>&1 | grep -v '^Hinweis'
[ ${PIPESTATUS[0]} = 0 ] || exit 1
M=/home/daviseib/.cache/qrx-bench/rival/ours-vk1211/mods
rm -f $M/qrx-client*.jar && cp versions/1.21.11/build/libs/qrx-client-1.6.1.90-dev+1.21.11.jar $M/
