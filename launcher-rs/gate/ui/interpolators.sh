#!/usr/bin/env bash
# Interpolator curves, JavaFX against qrx-ui.
here=$(cd "$(dirname "$0")" && pwd)
work=${QRX_GATE_UI_WORK:-$HOME/.cache/qrx-rs-gate/ui}
APP=${QRX_REF_APP:-$(ls -d $HOME/.qrx-client-dev/launcher-app/1.* | sort -V | tail -n 1)}
JH=/usr/lib/jvm/java-25-amazon-corretto
CP="$APP/launcher.jar:$APP/javafx-base-21.0.11-linux.jar:$APP/javafx-graphics-21.0.11-linux.jar:$APP/javafx-controls-21.0.11-linux.jar"
mkdir -p "$work/classes" "$work/home"
$JH/bin/javac -d "$work/classes" -cp "$CP" "$here/DumpInterpolators.java" || exit 1
$JH/bin/java -Duser.home="$work/home" -cp "$work/classes:$CP" DumpInterpolators > "$work/interpolators.txt" || exit 1
cd "$here/../.." && CARGO_BUILD_JOBS=4 "$here/../lib/cargo-fast" run -q -p qrx-ui --example interpolators -- "$work/interpolators.txt" 2>/dev/null
