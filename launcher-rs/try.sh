#!/bin/bash
# Try the Rust launcher on your screen.
#   ./try.sh            safe: a fresh made-up home (~/.cache/qrx-rs-try/home), nothing of yours is touched; sign in there if you like
#   ./try.sh --real     your QRX_ Client Tester data (~/.qrx-client-dev: account, profiles, skins). Close the Java tester launcher first.
#   ./try.sh --software same, but force the CPU renderer (what a VM without OpenGL gets)
# Builds target/release/qrx-launcher if it is missing or older than the sources (about 4 minutes the first time).
set -eu
here=$(cd "$(dirname "$0")" && pwd)
try=$HOME/.cache/qrx-rs-try
bin=$here/target/release/qrx-launcher
mode=safe; extra=()
for a in "$@"; do case "$a" in --real) mode=real ;; --software) extra+=(-Dqrx.software=true) ;; esac; done

if [ ! -x "$bin" ] || [ -n "$(find "$here"/qrx-*/src -newer "$bin" -name '*.rs' -print -quit)" ]; then
	echo "building the release launcher (about 4 minutes)..."
	( cd "$here" && CARGO_BUILD_JOBS=4 CARGO_INCREMENTAL=0 ~/.cargo/bin/cargo build --release -p qrx-app )
fi

# fonts, pictures, game jars and the like come from the Java launcher's jar
app=$HOME/.qrx-client-dev/launcher-app/$(tr -d '\n' < "$HOME/.qrx-client-dev/launcher-app/current.txt")
res=$try/resources
if [ ! -d "$res/gamejars" ]; then
	mkdir -p "$try/unpack" "$res"
	( cd "$try/unpack" && unzip -qo "$app/launcher.jar" 'net/qrxclient/launcher/*' )
	cp -r "$try/unpack/net/qrxclient/launcher/." "$res/"
	rm -rf "$try/unpack"
fi

if [ "$mode" = real ]; then
	echo "using your real tester data in ~/.qrx-client-dev"
	exec "$bin" -Dqrx.dev=true -Dqrx.resources="$res" "${extra[@]}"
fi
mkdir -p "$try/home"
# the client import looks for other launchers below $HOME: show the made-up home your real ones (read only use)
link() { [ -e "$1" ] && [ ! -e "$try/home/${1#$HOME/}" ] && mkdir -p "$(dirname "$try/home/${1#$HOME/}")" && ln -s "$1" "$try/home/${1#$HOME/}"; return 0; }
for d in .minecraft .lunarclient .var Documents/curseforge curseforge; do link "$HOME/$d"; done
for d in "$HOME"/.local/share/*; do
	case "$(basename "$d" | tr A-Z a-z)" in *prism*|*multimc*|*polymc*|*norisk*|*curse*|*modrinth*|*atlauncher*|*gdlauncher*|*ftb*|*technic*|*lunar*|*dawn*|*oneclient*|*feather*|*badlion*) link "$d" ;; esac
done
echo "safe mode: made-up home in $try/home (delete the folder to start over)"
HOME=$try/home exec "$bin" -Dqrx.dev=true -Dqrx.resources="$res" "${extra[@]}"
