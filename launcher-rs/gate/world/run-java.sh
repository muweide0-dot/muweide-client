#!/bin/bash
# QRX_GATE_INTRINSICS=1: the JVM as the shipping launcher runs it (without it the reference uses the fdlibm math)
# usage: run-java.sh <MainClass> [args...]   (runs inside whatever display is set; classes from ~/.cache/qrx-rs-gate/world/classes)
APP=/home/daviseib/.qrx-client-dev/launcher-app/$(cat /home/daviseib/.qrx-client-dev/launcher-app/current.txt)
W=/home/daviseib/.cache/qrx-rs-gate/world
mkdir -p $W/home
exec /usr/lib/jvm/java-25-amazon-corretto/bin/java $([ "$QRX_GATE_INTRINSICS" = 1 ] || echo -XX:+UnlockDiagnosticVMOptions -XX:DisableIntrinsic=_dsin,_dcos,_dexp,_dpow,_datan2) -Duser.home=$W/home $([ "$QRX_GATE_NOTOUR" = 1 ] || echo -Dqrx.launcherTour=gate) -Dqrx.arcadeRelay=127.0.0.1 -Dqrx.arcadeRelayPort=1 -Djavax.sound.sampled.SourceDataLine=net.qrxclient.launcher.sandbox.MixGate#qrxgate -Djavax.sound.sampled.Clip=net.qrxclient.launcher.sandbox.MixGate#qrxgate -Dprism.order=sw ${JAVA_EXTRA:-} --module-path "$APP/javafx-base-21.0.11-linux.jar:$APP/javafx-graphics-21.0.11-linux.jar:$APP/javafx-controls-21.0.11-linux.jar:$APP/javafx-swing-21.0.11-linux.jar" --add-modules javafx.controls,javafx.swing --enable-native-access=javafx.graphics --add-opens java.base/java.util=ALL-UNNAMED --add-opens javafx.graphics/javafx.scene=ALL-UNNAMED -cp "$W/classes:$APP/launcher.jar:$APP/gson-2.11.0.jar:$APP/webp-imageio-0.1.6.jar" "$@" > $W/java.log 2>&1
