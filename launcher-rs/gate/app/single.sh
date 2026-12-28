#!/bin/bash
# One group of tour steps in a work folder of its own (a dialog, an overlay, a launcher-tour stop leaves state behind, so each group runs alone):
#   gate/app/single.sh <tag> <steps, comma separated> [java -D flags] [rust -D flags]
# Java and Rust both run only those steps; prints compare.py's lines. Folder: ~/.cache/qrx-rs-gate/app-single-<tag>
set -u
here=$(cd "$(dirname "$0")" && pwd)
tag=$1; steps=$2; jflags=${3:-}; rflags=${4:-}
export QRX_GATE_WORK=$HOME/.cache/qrx-rs-gate/app-single-$tag
mkdir -p "$QRX_GATE_WORK"
JAVA_EXTRA="$jflags" "$here/ref.sh" "$steps" > /dev/null || exit 1
QRX_GATE_FLAGS="$rflags" "$here/run.sh" --rust-only "$steps"
