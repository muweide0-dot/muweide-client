#!/bin/bash
# Frame times while using the Locker and the Store (scripted by a tour file, real window in a virtual KWin, no network).
#   gate/perf/lag/run.sh <tour.txt> [name]     -> ~/.cache/qrx-rs-gate/lag/runs/<name>/   then: gate/perf/lag/lag.py <folder>
# Env: BIN (default: ~/.cache/qrx-rs-gate/lag/target/perf/qrx-launcher; pass a copy when cargo may overwrite it), RUST_FLAGS (more -D flags),
# PROFILE=1 (sampling profiler -> prof.txt, see prof.py), LAG_STRACE=1 (strace of file changes), KEEP_HOME=1 (re-use the made-up home).
# The home: the fixture session + the real, public store catalog cache (launcher-catalog.json + files, copied once into the scratch folder),
# every complete item owned through -Dqrx.tourOwned, so the grids are as full as the player's. Not KEEP_HOME: a fresh home every run
# (the cloak library fills on the first Locker visit; the tours start with a warm-up step).
set -u
here=$(cd "$(dirname "$0")" && pwd)
tour=$(readlink -f "$1"); name=${2:-$(basename "$tour" .txt)}
bin=${BIN:-$HOME/.cache/qrx-rs-gate/lag/target/perf/qrx-launcher}
base=$HOME/.cache/qrx-rs-gate/lag
out=$base/runs/$name
home=$HOME/.cache/qrx-rs-gate/app-lag/home
res=$HOME/.cache/qrx-rs-gate/app/resources
rm -rf "$out"; mkdir -p "$out" "$base/runtime"
if [ -z "${KEEP_HOME:-}" ] || [ ! -d "$home" ]; then
	"$here/../../app/fixtures.py" "$home" >/dev/null && "$here/../../app/smoke-seed.py" "$home"
	# the real, public store catalog and its files, copied once into the scratch folder (never linked: nothing here may touch the real cache)
	src=$base/cosmetics-src
	if [ ! -d "$src/files" ]; then mkdir -p "$src" && cp "$HOME/.qrx-client-dev/cache/cosmetics/launcher-catalog.json" "$HOME/.qrx-client-dev/cache/cosmetics/catalog.json" "$src/" && cp -r "$HOME/.qrx-client-dev/cache/cosmetics/files" "$src/files"; fi
	c=$home/.qrx-client-dev/cache/cosmetics; mkdir -p "$c"
	cp "$src/launcher-catalog.json" "$src/catalog.json" "$c/" && cp -rl "$src/files" "$c/files"
fi
# everything the catalog lists whose files are all here is owned, as for a player who is online (the missing ones would be downloaded)
owned=$(python3 -c "
import json,os;d=json.load(open('$home/.qrx-client-dev/cache/cosmetics/launcher-catalog.json'))
have=lambda i: all(os.path.exists('$home/.qrx-client-dev/cache/cosmetics/files/'+s) for s in (i.get('files') or {}).values())
print(','.join(i['id'] for i in d['items'] if have(i)))")
tag=lag$$
inner=$out/inner.sh
cat > "$inner" <<INNER
#!/bin/bash
dbus-update-activation-environment DISPLAY=:99 WAYLAND_DISPLAY=qrx-bench-no-display XDG_DESKTOP_PORTAL_DIR=\$HOME/.cache/qrx-empty-portal
# the line above: D-Bus-activated helpers (kwallet, desktop portal) of this nested session must not reach the real desktop
xwininfo -root >/dev/null 2>&1; sleep 1
env -i HOME=$home PATH=/usr/bin:/bin LANG=C.UTF-8 XDG_RUNTIME_DIR=\$XDG_RUNTIME_DIR WAYLAND_DISPLAY=\$WAYLAND_DISPLAY DISPLAY=\${DISPLAY:-} \\
	JAVA_HOME=/usr/lib/jvm/java-25-amazon-corretto RUST_BACKTRACE=1 QRX_PERF=$out/perf.log ${PROFILE:+QRX_PROFILE=$out/prof.txt} \\
	unshare -rn timeout 300 ${LAG_STRACE:+strace -f -tt -e trace=openat,unlinkat,unlink,rename,renameat,renameat2,mkdir -o $out/strace.txt} $bin -Dqrx.dev=true -Dqrx.launcherTour=$out/tour -Dqrx.tourOwned=$owned -Dqrx.resources=$res -Dqrx.perfTag=$tag -Dqrx.lagTour=$tour \${LAG_FLAGS:-} ${RUST_FLAGS:-} > $out/run.log 2>&1
echo \$? > $out/exitcode
INNER
chmod +x "$inner"
python3 "$here/../sample.py" qrx-launcher "$tag" "$out/proc.txt" &
sampler=$!
env -u DISPLAY -u WAYLAND_DISPLAY -u DBUS_SESSION_BUS_ADDRESS flock /tmp/qrx-gui.lock dbus-run-session -- \
	kwin_wayland --virtual --xwayland --no-lockscreen --width 1920 --height 1080 --exit-with-session "$inner" > "$out/kwin.log" 2>&1
wait $sampler 2>/dev/null
~/.cache/qrx-bench/bench/cleanup.sh
echo "launcher exit code $(cat "$out/exitcode" 2>/dev/null); leftover: $(pgrep -f -- "-Dqrx.perfTag=$tag" | wc -l)"
cp "$home/.qrx-client-dev/logs/launcher.log" "$out/launcher.log" 2>/dev/null
grep -c "panicked" "$out/run.log" | sed 's/^/panics: /'
