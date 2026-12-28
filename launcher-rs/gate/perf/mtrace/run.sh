#!/bin/bash
# Live malloc bytes by call stack (the C / C++ side too: GL driver, Skia, fontconfig, audio), at Home.
#   gate/perf/mtrace/run.sh <binary with symbols> [name]   -> ~/.cache/qrx-rs-gate/mtrace/<name>/dump.<n> (every 5 s)
#   then: gate/perf/mtrace/analyze.py <dump> [top N]   (GL_CALLERS=n: driver bytes by the first n frames in the binary; GL_PREFIX=skia|rust:qrx_ui|... for other owners)
# An LD_PRELOAD tracer (mtrace.c): the binary is started through a wrapper named qrx-launcher, by gate/perf/run.sh (35 s on Home, then the Store).
# Its own tables are anonymous memory: never quote RSS from a traced run.
set -u
here=$(cd "$(dirname "$0")" && pwd)
bin=$(readlink -f "$1"); name=${2:-run}
out=$HOME/.cache/qrx-rs-gate/mtrace/$name
rm -rf "$out"; mkdir -p "$out/wrap"
gcc -O2 -shared -fPIC -o "$out/libmtrace.so" "$here/mtrace.c" -ldl -lpthread || exit 1
cat > "$out/wrap/qrx-launcher" <<W
#!/bin/bash
exec env LD_PRELOAD=$out/libmtrace.so MTRACE_OUT=$out/dump MTRACE_EVERY=5 $bin "\$@"
W
chmod +x "$out/wrap/qrx-launcher"
BIN=$out/wrap/qrx-launcher PERF_SCRATCH=$out/perf RUST_FLAGS="-Dqrx.perfTour=35,5 -Dqrx.perfPages=store" "$here/../run.sh" rust smoke
grep -E "idle_home_end|mem home-idle" "$out/perf/rust-smoke/perf.log" | cut -c1-200
for f in "$out"/dump.*; do echo "$f $(head -1 "$f")"; done
