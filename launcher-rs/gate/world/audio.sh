#!/bin/bash
# Audio gate: every effect and music track, Java synth vs Rust synth (sample by sample).
here=$(cd "$(dirname "$0")" && pwd)
W=/home/daviseib/.cache/qrx-rs-gate/world
"$here/build-java.sh" || exit 1
export CARGO_INCREMENTAL=0
rm -rf $W/audio-java
APP=/home/daviseib/.qrx-client-dev/launcher-app/$(cat /home/daviseib/.qrx-client-dev/launcher-app/current.txt)
/usr/lib/jvm/java-25-amazon-corretto/bin/java -Duser.home=$W/home -Dqrx.launcherTour=gate --module-path "$APP/javafx-base-21.0.11-linux.jar:$APP/javafx-graphics-21.0.11-linux.jar" --add-modules javafx.graphics -cp "$W/classes:$APP/launcher.jar:$APP/gson-2.11.0.jar" net.qrxclient.launcher.sandbox.AudioGate $W/audio-java || exit 1
(cd "$here/../.." && CARGO_BUILD_JOBS=4 "$here/../lib/cargo-fast" run -q --release -p qrx-world --example gate_audio $W/audio-java) || exit 1

# the mixer itself: the real Java mix thread writes into a fake sound line (no device is opened)
mkdir -p $W/classes/META-INF/services
echo net.qrxclient.launcher.sandbox.MixGate > $W/classes/META-INF/services/javax.sound.sampled.spi.MixerProvider
/usr/lib/jvm/java-25-amazon-corretto/bin/java -Duser.home=$W/home "-Djavax.sound.sampled.SourceDataLine=net.qrxclient.launcher.sandbox.MixGate#qrxgate" --module-path "$APP/javafx-base-21.0.11-linux.jar:$APP/javafx-graphics-21.0.11-linux.jar:$APP/javafx-controls-21.0.11-linux.jar" --add-modules javafx.graphics,javafx.controls -cp "$W/classes:$APP/launcher.jar:$APP/gson-2.11.0.jar" net.qrxclient.launcher.sandbox.MixGate "$here/mix.txt" $W/mix-java.raw || exit 1
(cd "$here/../.." && CARGO_BUILD_JOBS=4 "$here/../lib/cargo-fast" run -q --release -p qrx-world --example gate_audio mix "$here/mix.txt" $W/mix-java.raw)
