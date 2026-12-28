#!/bin/bash
# The whole launcher, twice, in a throwaway home without network. Fails on a bad exit code, a panic, a page that didn't
# come up, or an ERROR / exception line in the launcher's own log.
#  1. offscreen with the animations ON (`-Dqrx.motion=true`): every page, page changes faster than their animations,
#     popovers, search, emote wheel, Konami code, the Home arcade, the Advent calendar, every theme (gate_c.rs, 99-smoke)
#  2. the real window loop inside a virtual KWin (no window on the owner's screen): every page (`-Dqrx.smoke`), 3D on
#     its own thread as in a real start
# usage: gate/app/smoke.sh        -> ~/.cache/qrx-rs-gate/app-c/smoke/{NN-page.png,smoke.txt,run.log,offscreen.log}
set -u
here=$(cd "$(dirname "$0")" && pwd)
work=${QRX_GATE_WORK:-$HOME/.cache/qrx-rs-gate/app-c}
out=$work/smoke
home=$work/home-smoke
case "$home" in *".cache/qrx-rs-gate/app"*) ;; *) echo "only inside the gate folder"; exit 2;; esac
export CARGO_BUILD_JOBS=4 CARGO_INCREMENTAL=0
mkdir -p "$work"
(cd "$here/../.." && "$here/../lib/cargo-fast" build -q -p qrx-app 2>"$work/build.log") || { grep -E "^error" -A8 "$work/build.log" | head -40; exit 1; }
bin=$here/../../target/debug/qrx-launcher
rm -rf "$out"; mkdir -p "$out/offscreen" "$work/runtime"
fail=0

check_logs() {	# $1 = run log
	if grep -q "panicked at" "$1"; then echo "PANIC:"; grep -m3 -A6 "panicked at" "$1"; fail=1; fi
	local log=$home/.qrx-client-dev/logs/launcher.log
	if [ -f "$log" ]; then
		bad=$(grep -E "ERROR|SEVERE|Exception|panicked|failed to start" "$log" | head -10)
		[ -n "$bad" ] && { echo "launcher.log:"; echo "$bad"; fail=1; }
	fi
}

# 1. offscreen, motion on
"$here/fixtures.py" "$home" && "$here/smoke-seed.py" "$home" || exit 1
# the offscreen run wears wings, a cloak, an aura and bodywear on Home
owned=$("$here/look-seed.py" "$home" | tail -1)
env -i HOME="$home" PATH=/usr/bin:/bin LANG=C.UTF-8 XDG_RUNTIME_DIR="$work/runtime" JAVA_HOME=/usr/lib/jvm/java-25-amazon-corretto RUST_BACKTRACE=1 \
	unshare -rn timeout 300 "$bin" -Dqrx.dev=true -Dqrx.motion=true "$owned" "-Dqrx.gateTour=$out/offscreen" -Dqrx.gateSteps=99-smoke \
	"-Dqrx.launcherTour=$out/offscreen" "-Dqrx.resources=$work/resources" > "$out/offscreen.log" 2>&1
code=$?
[ $code = 0 ] || { echo "offscreen run ended with $code"; tail -15 "$out/offscreen.log"; fail=1; }
grep -q "smoke: done" "$out/offscreen.log" || { echo "offscreen run did not finish"; grep "smoke:" "$out/offscreen.log" | tail -3; fail=1; }
check_logs "$out/offscreen.log"
echo "offscreen: $(grep -c '^smoke:' "$out/offscreen.log") steps (3D player, arcade start / leave and the Play card are asserted)"

# 2. the real window loop
"$here/fixtures.py" "$home" && "$here/smoke-seed.py" "$home" || exit 1
inner=$work/smoke-inner.sh
cat > "$inner" <<INNER
#!/bin/bash
# only the nested Wayland session is passed in; no network (unshare -rn), nothing of the real account or session
exec env -i HOME=$home PATH=/usr/bin:/bin LANG=C.UTF-8 XDG_RUNTIME_DIR=\$XDG_RUNTIME_DIR WAYLAND_DISPLAY=\$WAYLAND_DISPLAY \\
	JAVA_HOME=/usr/lib/jvm/java-25-amazon-corretto RUST_BACKTRACE=1 QRX_3D_ASYNC=1 \\
	unshare -rn timeout 240 $bin -Dqrx.dev=true -Dqrx.smoke=$out -Dqrx.resources=$work/resources \${SMOKE_FLAGS:-} > $out/run.log 2>&1
INNER
chmod +x "$inner"
trap '~/.cache/qrx-bench/bench/cleanup.sh' EXIT
env -u DISPLAY -u WAYLAND_DISPLAY -u DBUS_SESSION_BUS_ADDRESS SMOKE_FLAGS="${SMOKE_FLAGS:-}" flock /tmp/qrx-gui.lock dbus-run-session -- \
	kwin_wayland --virtual --xwayland --no-lockscreen --width 1920 --height 1080 --exit-with-session "$inner" > "$work/smoke-kwin.log" 2>&1
result=$(cat "$out/smoke.txt" 2>/dev/null || echo "no report")
echo "windowed: $result"
case "$result" in OK*) ;; *) fail=1; tail -15 "$out/run.log";; esac
check_logs "$out/run.log"
echo "$(ls "$out"/*.png 2>/dev/null | wc -l) pictures in $out"
[ $fail = 0 ] && echo "SMOKE OK" || echo "SMOKE FAILED"
exit $fail
