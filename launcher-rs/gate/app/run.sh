#!/bin/bash
# The qrx-app gate: the Rust launcher draws the same pages without a window (no display, no network, throwaway home)
# and its node boxes are compared with the Java launcher 1.6.2.2's.
# usage: gate/app/run.sh [--rust-only] [steps, comma separated]   -> ~/.cache/qrx-rs-gate/app/{java,rust}
set -u
here=$(cd "$(dirname "$0")" && pwd)
work=${QRX_GATE_WORK:-$HOME/.cache/qrx-rs-gate/app}
rust_only=0
[ "${1:-}" = "--rust-only" ] && { rust_only=1; shift; }
steps=${1:-01-home,01a-library,03-settings}
if [ $rust_only = 0 ]; then "$here/ref.sh" "$steps" >/dev/null || exit 1; fi
(cd "$here/../.." && CARGO_BUILD_JOBS=4 CARGO_INCREMENTAL=0 "$here/../lib/cargo-fast" build -q -p qrx-app 2>"$work/build.log") || { grep -E "^error" -A8 "$work/build.log" | head -40; exit 1; }
bin=$here/../../target/debug/qrx-launcher
"$here/fixtures.py" "$work/home-rust" || exit 1
[ -n "${QRX_GATE_SEED:-}" ] && cp -r "$QRX_GATE_SEED/." "$work/home-rust/"
# what the Java launcher carries inside its jar (gamejars/, modconfig/), for the profiles in the fixtures
if [ ! -d "$work/resources/gamejars" ]; then
	mkdir -p "$work/unpack" "$work/resources"
	unzip -qo "${QRX_GATE_APP:-$HOME/.qrx-client-dev/launcher-app/1.6.2.2}/launcher.jar" 'net/qrxclient/launcher/modconfig/*' 'net/qrxclient/launcher/gamejars/1.21.11.jar' \
		'net/qrxclient/launcher/gamejars/1.21.4.jar' 'net/qrxclient/launcher/gamejars/26.2.jar' 'net/qrxclient/launcher/gamejars/1.8.9.jar' 'net/qrxclient/launcher/gamejars/*.vulkan' 2>/dev/null -d "$work/unpack"
	cp -r "$work/unpack/net/qrxclient/launcher/." "$work/resources/"
	rm -rf "$work/unpack"
fi
rm -rf "$work/rust"; mkdir -p "$work/rust" "$work/runtime"
# the bundled Store art (wings, pets, cloaks)
if [ ! -d "$work/resources/wings" ]; then
	mkdir -p "$work/unpack" "$work/resources"
	unzip -qo "${QRX_GATE_APP:-$HOME/.qrx-client-dev/launcher-app/1.6.2.2}/launcher.jar" 'net/qrxclient/launcher/wings/*' 'net/qrxclient/launcher/pets/*' 'net/qrxclient/launcher/store/*' -d "$work/unpack"
	cp -r "$work/unpack/net/qrxclient/launcher/." "$work/resources/"
	rm -rf "$work/unpack"
fi
# env -i: nothing of the real session (display, D-Bus, accounts) reaches the launcher
env -i HOME="$work/home-rust" PATH=/usr/bin:/bin LANG="${LANG:-C.UTF-8}" XDG_RUNTIME_DIR="$work/runtime" JAVA_HOME=/usr/lib/jvm/java-25-amazon-corretto \
	unshare -rn timeout 200 "$bin" "-Dqrx.gateTour=$work/rust" "-Dqrx.gateSteps=$steps" ${QRX_GATE_SCRIPT:+-Dqrx.gateScript=$QRX_GATE_SCRIPT} "-Dqrx.launcherTour=$work/rust" "-Dqrx.gateVersion=$(basename "${QRX_GATE_APP:-$HOME/.qrx-client-dev/launcher-app/1.6.2.2}")" -Dqrx.dev=true "-Dqrx.resources=$work/resources" ${QRX_GATE_FLAGS:-} > "$work/rust.log" 2>&1
code=$?
[ $code = 0 ] || { echo "rust launcher ended with $code"; tail -20 "$work/rust.log"; exit 1; }
"$here/compare.py" "$work/java" "$work/rust"
