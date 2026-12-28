#!/bin/bash
# Several runs of one tour in ONE virtual KWin session (one wait for /tmp/qrx-gui.lock), each on a fresh made-up home, one after the
# other, so two builds can be compared under the same load:
#   gate/perf/lag/compare.sh <tour.txt> <label=binary>...      e.g. new=/path/a old=/path/b new=/path/a old=/path/b
# Results: ~/.cache/qrx-rs-gate/lag/runs/<label>-<n>/ (then lag.py on each). PROFILE=1 adds the sampling profiler to every run.
set -u
here=$(cd "$(dirname "$0")" && pwd)
tour=$(readlink -f "$1"); shift
base=$HOME/.cache/qrx-rs-gate/lag
res=$HOME/.cache/qrx-rs-gate/app/resources
src=$base/cosmetics-src
if [ ! -d "$src/files" ]; then mkdir -p "$src" && cp "$HOME/.qrx-client-dev/cache/cosmetics/launcher-catalog.json" "$HOME/.qrx-client-dev/cache/cosmetics/catalog.json" "$src/" && cp -r "$HOME/.qrx-client-dev/cache/cosmetics/files" "$src/files"; fi
stamp=$(date +%H%M%S)
inner=$base/compare-$stamp.sh
echo '#!/bin/bash' > "$inner"
echo 'xwininfo -root >/dev/null 2>&1; sleep 1' >> "$inner"
n=0
for spec in "$@"; do
	n=$((n + 1)); label=${spec%%=*}; bin=${spec#*=}
	name=$label-$n; out=$base/runs/$name; home=$HOME/.cache/qrx-rs-gate/app-lag/home-$name
	rm -rf "$out"; mkdir -p "$out"
	"$here/../../app/fixtures.py" "$home" >/dev/null && "$here/../../app/smoke-seed.py" "$home"
	c=$home/.qrx-client-dev/cache/cosmetics; mkdir -p "$c"
	cp "$src/launcher-catalog.json" "$src/catalog.json" "$c/" && cp -rl "$src/files" "$c/files"
	owned=$(python3 -c "
import json,os;d=json.load(open('$c/launcher-catalog.json'))
have=lambda i: all(os.path.exists('$c/files/'+s) for s in (i.get('files') or {}).values())
print(','.join(i['id'] for i in d['items'] if have(i)))")
	cat >> "$inner" <<INNER
env -i HOME=$home PATH=/usr/bin:/bin LANG=C.UTF-8 XDG_RUNTIME_DIR=\$XDG_RUNTIME_DIR WAYLAND_DISPLAY=\$WAYLAND_DISPLAY DISPLAY=\${DISPLAY:-} \\
	JAVA_HOME=/usr/lib/jvm/java-25-amazon-corretto RUST_BACKTRACE=1 QRX_PERF=$out/perf.log ${PROFILE:+QRX_PROFILE=$out/prof.txt} \\
	unshare -rn timeout 300 $bin -Dqrx.dev=true -Dqrx.launcherTour=$out/tour -Dqrx.tourOwned=$owned -Dqrx.resources=$res -Dqrx.lagTour=$tour > $out/run.log 2>&1
echo \$? > $out/exitcode
sleep 2
INNER
done
chmod +x "$inner"
env -u DISPLAY -u WAYLAND_DISPLAY -u DBUS_SESSION_BUS_ADDRESS flock /tmp/qrx-gui.lock dbus-run-session -- \
	kwin_wayland --virtual --xwayland --no-lockscreen --width 1920 --height 1080 --exit-with-session "$inner" > "$base/compare-$stamp.kwin.log" 2>&1
~/.cache/qrx-bench/bench/cleanup.sh
rm -f "$inner"
echo "done"
