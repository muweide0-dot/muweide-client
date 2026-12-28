#!/usr/bin/env bash
# Deploys the QRX_ server (jar), its nginx config, the host firewall, the share page script and the staff panel app
# (staff-site/) to the production box,
# keeping a backup of what was there. Safe to run again. Clients are NOT released by this.
#
#   tools/server/deploy-server.sh            -> qrx-brand (the ssh alias in ~/.ssh/config; production since 2026-11-07)
#   tools/server/deploy-server.sh user@host
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../.."
TARGET="${1:-qrx-brand}"

./gradlew :server:shadowJar -q
# dev.qrx.invalid (QRX_ Bridge docs + plugin jar): module list, config.yml and the jar are built first.
tools/devsite/build.sh
ssh "$TARGET" 'install -d -m 2775 -g qrx /var/www/dev.qrx.invalid'
rsync -rlptz --delete --chmod=D2775,F664 dev-site/ "$TARGET:/var/www/dev.qrx.invalid/"
# The staff panel's static app (staff.qrx.invalid) - before nginx, whose config serves it.
ssh "$TARGET" 'install -d -m 2775 -g qrx /var/www/staff.qrx.invalid'
rsync -rlptz --delete --chmod=D2775,F664 --exclude staff.part.js staff-site/ "$TARGET:/var/www/staff.qrx.invalid/"
scp -q server/build/libs/qrx-server.jar tools/server/nginx/qrx.conf tools/server/host/firewall.nft qrx-site/assets/clip.js \
	tools/server/nginx/snippets/qrx-library.conf tools/server/nginx/snippets/qrx-library-proxy.conf "$TARGET:/tmp/"
ssh "$TARGET" 'bash -s' <<'REMOTE'
set -euo pipefail
stamp=$(date +%F-%H%M%S)
mkdir -p /opt/qrx/backups
cp /opt/qrx/server/qrx-server.jar "/opt/qrx/backups/qrx-server.jar.$stamp"
cp /etc/nginx/conf.d/qrx.conf "/opt/qrx/backups/qrx.conf.$stamp"
cp /etc/qrx/firewall.nft "/opt/qrx/backups/firewall.nft.$stamp" 2>/dev/null || true
# keep only the 5 newest copies of each file kind (every deploy adds a ~280 MB jar - they filled the disk in 2026-11)
for kind in qrx-server.jar qrx-library.jar qrx-panel.jar qrx-bot.jar qrx.conf qrx-library.conf qrx-library-proxy.conf firewall.nft; do
	{ ls -1t /opt/qrx/backups/"$kind".* 2>/dev/null || true; } | tail -n +6 | xargs -r rm -f --
done

install -m 640 -o root -g qrx /tmp/qrx-server.jar /opt/qrx/server/qrx-server.jar
install -m 644 /tmp/qrx.conf /etc/nginx/conf.d/qrx.conf
# the Library's snippets (qrx.conf includes them; see deploy-library.sh)
install -d -m 700 -o www-data -g root /var/cache/nginx/qrx-library
install -m 644 /tmp/qrx-library.conf /tmp/qrx-library-proxy.conf /etc/nginx/snippets/
if nginx -t 2>/dev/null; then
	systemctl reload nginx
else
	echo "nginx config invalid - putting the old one back"
	cp "/opt/qrx/backups/qrx.conf.$stamp" /etc/nginx/conf.d/qrx.conf
	nginx -t && systemctl reload nginx
fi
# World Hosting relay port (25600/tcp) - only our own table is replaced, never Docker's rules.
install -m 600 /tmp/firewall.nft /etc/qrx/firewall.nft
systemctl restart qrx-firewall
install -d /var/www/qrx.invalid/assets
install -m 664 /tmp/clip.js /var/www/qrx.invalid/assets/clip.js
chgrp qrx /var/www/qrx.invalid/assets/clip.js 2>/dev/null || true

systemctl restart qrx-server
for i in $(seq 1 20); do
	curl -fsS http://127.0.0.1:8787/v1/health >/dev/null 2>&1 && break
	sleep 1
done
echo "health:   $(curl -fsS http://127.0.0.1:8787/v1/health)"
echo "partners: $(curl -fsS http://127.0.0.1:8787/v1/partners)"
echo "worlds:   $(curl -fsS http://127.0.0.1:8787/v1/worlds/public)"
ss -ltn | grep -q ':25600 ' && echo "relay:    listening on 25600" || echo "relay:    NOT listening"
ss -lun | grep -q ':25600 ' && echo "voice:    listening on 25600/udp" || echo "voice:    NOT listening"
tail -n 5 /var/log/nginx/error.log 2>/dev/null || true
rm -f /tmp/qrx-server.jar /tmp/qrx.conf /tmp/firewall.nft /tmp/clip.js /tmp/qrx-library.conf /tmp/qrx-library-proxy.conf
REMOTE
echo "Deployed. Backups are in /opt/qrx/backups on $TARGET."
