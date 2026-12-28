#!/bin/bash
# The Java reference: the 1.6.2.2 launcher's tour over the made-up home, in a virtual KWin and without any network.
# usage: gate/app/ref.sh [tour steps, comma separated]   -> ~/.cache/qrx-rs-gate/app/java/<step>.{png,json}
set -u
here=$(cd "$(dirname "$0")" && pwd)
work=${QRX_GATE_WORK:-$HOME/.cache/qrx-rs-gate/app}
steps=${1:-01-home,01a-library,03-settings}
APP=${QRX_GATE_APP:-$HOME/.qrx-client-dev/launcher-app/1.6.2.2}
JH=/usr/lib/jvm/java-25-amazon-corretto
# Java reference cache (gate/lib/refcache.py): the Java side only runs when its inputs changed. QRX_GATE_NOCACHE=1 = always run.
rc="$here/../lib/refcache.py"
key=$(python3 "$rc" key j: t: "s:app-ref|$steps|${JAVA_EXTRA:-}|${QRX_GATE_DUMPER:-}|${QRX_GATE_SCRIPT:+script}|${QRX_GATE_JVM_ARGS--en}" f:"$here/DumpLauncher.java" f:"$here/ExtraDialogs.java" f:"$here/fixtures.py" \
	${QRX_GATE_SCRIPT:+f:"$QRX_GATE_SCRIPT"} ${QRX_GATE_SEED:+f:"$QRX_GATE_SEED"} ${QRX_GATE_DUMPER:+f:"$here/$QRX_GATE_DUMPER.java"}) || key=
if [ -n "$key" ] && [ -z "${QRX_GATE_KEEP:-}" ] && python3 "$rc" fetch "$key" "$work/java"; then ls "$work/java"; exit 0; fi
mkdir -p "$work/classes"
[ -n "${QRX_GATE_KEEP:-}" ] || rm -rf "$work/java"; mkdir -p "$work/java"   # QRX_GATE_KEEP=1: add steps to what is there
if [ -n "${QRX_GATE_KEEP:-}" ]; then for s in ${steps//,/ }; do rm -f "$work/java/$s".*; done; mkdir -p "$work/keep"; mv "$work/java"/* "$work/keep"/ 2>/dev/null; fi
"$here/fixtures.py" "$work/home-java" || exit 1
# QRX_GATE_SEED=<folder>: extra files laid over the made-up home (the same for both sides)
[ -n "${QRX_GATE_SEED:-}" ] && cp -r "$QRX_GATE_SEED/." "$work/home-java/"
CP="$APP/launcher.jar:$APP/gson-2.11.0.jar:$APP/webp-imageio-0.1.6.jar"
$JH/bin/javac -d "$work/classes" -cp "$CP:$APP/javafx-base-21.0.11-linux.jar:$APP/javafx-graphics-21.0.11-linux.jar:$APP/javafx-controls-21.0.11-linux.jar:$APP/javafx-swing-21.0.11-linux.jar" "$here/DumpLauncher.java" "$here/ExtraDialogs.java" ${QRX_GATE_DUMPER:+"$here/$QRX_GATE_DUMPER.java"} || exit 1
inner=$work/kwin-inner.sh
cat > "$inner" <<INNER
#!/bin/bash
unshare -rn timeout 200 $JH/bin/java -Duser.home=$work/home-java -Dqrx.launcherTour=$work/java -Dqrx.launcherTourOnly=$steps ${JAVA_EXTRA:-}${QRX_GATE_SCRIPT:+ -Dqrx.gateScript=$QRX_GATE_SCRIPT -Dqrx.launcherTourStay=150} -Dqrx.serverUrl=http://127.0.0.1:9 \
 --module-path $APP/javafx-base-21.0.11-linux.jar:$APP/javafx-graphics-21.0.11-linux.jar:$APP/javafx-controls-21.0.11-linux.jar:$APP/javafx-swing-21.0.11-linux.jar --add-modules javafx.controls,javafx.graphics,javafx.swing \
 --enable-native-access=ALL-UNNAMED --add-exports=javafx.graphics/com.sun.javafx.stage=ALL-UNNAMED --add-exports=javafx.graphics/com.sun.glass.ui=ALL-UNNAMED --add-opens=javafx.graphics/com.sun.javafx.tk.quantum=ALL-UNNAMED ${QRX_GATE_JVM_ARGS--Duser.language=en -Duser.country=US} \
 -Xmx768m -XX:ErrorFile=$work/hs_err_pid%p.log -cp $work/classes:$CP ${QRX_GATE_DUMPER:-DumpLauncher} > $work/java.log 2>&1
echo \$? > $work/java.exit
INNER
rm -f "$work/java.exit"
chmod +x "$inner"
env -u DISPLAY -u WAYLAND_DISPLAY -u DBUS_SESSION_BUS_ADDRESS flock /tmp/qrx-gui.lock dbus-run-session -- kwin_wayland --virtual --xwayland --no-lockscreen --width 1920 --height 1080 --exit-with-session "$inner" > "$work/kwin.log" 2>&1
~/.cache/qrx-bench/bench/cleanup.sh
[ -d "$work/keep" ] && { mv "$work/keep"/* "$work/java"/ 2>/dev/null; rmdir "$work/keep"; }
[ -n "$key" ] && [ -z "${QRX_GATE_KEEP:-}" ] && [ "$(cat "$work/java.exit" 2>/dev/null)" = 0 ] && ls "$work/java"/*.json >/dev/null 2>&1 && python3 "$rc" store "$key" "$work/java"
ls "$work/java"
