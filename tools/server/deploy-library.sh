#!/usr/bin/env bash
# Deploys the QRX_ Library (library/ -> qrx-library.jar) as its own systemd service next to qrx-server, plus the nginx
# pieces that front it (limits, cache, /packs). Safe to run again; keeps backups; never restarts qrx-server.
#
#   tools/server/deploy-library.sh             -> qrx-brand
#   tools/server/deploy-library.sh user@host
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../.."
TARGET="${1:-qrx-brand}"

./gradlew :library:shadowJar -q
# the seed map helper (cubiomes, static binary - the server has no compiler)
library/native/build.sh
scp -q library/native/seedmap-linux-x64 library/build/libs/qrx-library.jar tools/server/systemd/qrx-library.service tools/server/nginx/qrx.conf \
	tools/server/nginx/snippets/qrx-library.conf tools/server/nginx/snippets/qrx-library-proxy.conf "$TARGET:/tmp/"
ssh "$TARGET" 'bash -s' <<'REMOTE'
set -euo pipefail
stamp=$(date +%F-%H%M%S)
mkdir -p /opt/qrx/backups
id qrx-library >/dev/null 2>&1 || useradd --system --gid qrx --home-dir /nonexistent --shell /usr/sbin/nologin qrx-library
install -d -m 755 -o root -g qrx /opt/qrx/library
# data: other users may pass through (nginx serves data/packs) but not list or read anything else
install -d -m 2751 -o qrx-library -g qrx /opt/qrx/library/data
install -d -m 755 -o qrx-library -g qrx /opt/qrx/library/data/packs
install -d -m 700 -o www-data -g root /var/cache/nginx/qrx-library
[ -f /opt/qrx/library/qrx-library.jar ] && cp /opt/qrx/library/qrx-library.jar "/opt/qrx/backups/qrx-library.jar.$stamp"
# keep only the 5 newest copies of each file kind (every deploy adds a ~280 MB jar - they filled the disk in 2026-11)
for kind in qrx-server.jar qrx-library.jar qrx-panel.jar qrx-bot.jar qrx.conf qrx-library.conf qrx-library-proxy.conf firewall.nft; do
	{ ls -1t /opt/qrx/backups/"$kind".* 2>/dev/null || true; } | tail -n +6 | xargs -r rm -f --
done
install -m 640 -o root -g qrx /tmp/qrx-library.jar /opt/qrx/library/qrx-library.jar
install -d -m 750 -o qrx-library -g qrx /opt/qrx/library/data/bin
install -m 750 -o root -g qrx /tmp/seedmap-linux-x64 /opt/qrx/library/data/bin/seedmap
if [ ! -f /etc/qrx/library.env ]; then
	owners=$(grep -E '^QRX_OWNERS=' /etc/qrx/server.env 2>/dev/null | cut -d= -f2- || true)
	printf 'LIBRARY_OWNERS=%s\nLIBRARY_ADMIN_TOKEN=%s\n' "$owners" "$(head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n')" > /etc/qrx/library.env
	chown root:qrx /etc/qrx/library.env
	chmod 640 /etc/qrx/library.env
fi
install -m 644 /tmp/qrx-library.service /etc/systemd/system/qrx-library.service
systemctl daemon-reload
systemctl enable --now qrx-library >/dev/null 2>&1 || true
systemctl restart qrx-library

cp /etc/nginx/conf.d/qrx.conf "/opt/qrx/backups/qrx.conf.$stamp"
for f in qrx-library.conf qrx-library-proxy.conf; do
	[ -f "/etc/nginx/snippets/$f" ] && cp "/etc/nginx/snippets/$f" "/opt/qrx/backups/$f.$stamp"
	install -m 644 "/tmp/$f" "/etc/nginx/snippets/$f"
done
install -m 644 /tmp/qrx.conf /etc/nginx/conf.d/qrx.conf
if nginx -t 2>/dev/null; then
	# new limit zones need a restart, not a reload (see README gotchas)
	systemctl restart nginx
else
	echo "nginx config invalid - putting the old one back"
	nginx -t || true
	cp "/opt/qrx/backups/qrx.conf.$stamp" /etc/nginx/conf.d/qrx.conf
	nginx -t && systemctl reload nginx
	exit 1
fi
for i in $(seq 1 30); do
	curl -fsS http://127.0.0.1:8791/v2/health >/dev/null 2>&1 && break
	sleep 1
done
echo "library:  $(curl -sS http://127.0.0.1:8791/v2/health)"
echo "qrx:     $(curl -sS http://127.0.0.1:8787/v1/health)"
systemctl show qrx-library -p MemoryCurrent -p CPUQuotaPerSecUSec | tr '\n' ' '; echo
rm -f /tmp/seedmap-linux-x64 /tmp/qrx-library.jar /tmp/qrx-library.service /tmp/qrx.conf /tmp/qrx-library.conf /tmp/qrx-library-proxy.conf
REMOTE
echo "Library deployed. Kill switch: tools/server/library-switch.sh off|on [render|ping|heavy|write|request]"
