# QRX_ on the production server

Production runs on the shared Debian 12 server (`ssh qrx-new`). FlipSMP lives there too
(`/home/pwjzns/flipsmp`, Docker) and its **Caddy container owns ports 80/443** - never bind anything
public on them or recreate those containers.

```
browser ─TLS─> Caddy (Docker, Let's Encrypt) ─> nginx 172.18.0.1:8080 ─┬─> /var/www/qrx.invalid (website)
                                                                        ├─> 127.0.0.1:8787 qrx-server (API, /v1)
                                                                        └─> 127.0.0.1:8790 qrx-panel
old server: client.asteriasmp.net ─> https://api.qrx.invalid (pre-0.9.8 clients, while it's online)
```

| Piece | Where |
|---|---|
| Caddy block for the QRX_ hosts | `caddy/qrx.caddy`, appended to `/home/pwjzns/flipsmp/Caddyfile` |
| nginx | `nginx/qrx.conf` + `nginx/snippets/` → `/etc/nginx/conf.d/`, `/etc/nginx/snippets/` |
| Services | `systemd/` → `qrx-server`, `qrx-bot`, `qrx-panel`, `qrx-backup.timer`, `qrx-firewall` |
| Files | `/opt/qrx/{server,bot,panel,backups}`, secrets in `/etc/qrx/*.env` (root, 600) |
| Panel accounts | `/etc/qrx-panel/users.json` - add/reset: `sudo qrx-panel-adduser <name>` |
| Firewall | own nft table `inet qrx_host` (`host/firewall.nft`) - never `nft flush ruleset` (Docker) |

## Everyday

- **Website:** `qrx-site/deploy.sh` (build, upload, IndexNow ping).
- **Server / bot / panel jar:** `./gradlew :server:shadowJar` (or `:bot:` / `:panel:`), then
  `scp <jar> qrx-new:/opt/qrx/<server|bot|panel>/` → `chown root:qrx`, `chmod 640`, restart the service
  (or use the panel's Server page).
- **Logs, restarts, files, backups:** https://panel.qrx.invalid (password + authenticator code).
- **Backups:** nightly at ~04:20 into `/opt/qrx/backups`, 14 days kept; "Start" on `qrx-backup` in the panel runs one now.

## Gotchas

- After changing a `limit_req_zone`/`limit_conn_zone` key in nginx, **restart** nginx - a reload fails
  silently and keeps the old config (only `/var/log/nginx/error.log` says so).
- Append to the Caddyfile in place (it's a single-file bind mount; replacing the file hides the change from
  the container), then `docker exec caddy caddy validate ...` and `caddy reload`.
- `setup-qrx-host.sh` is safe to run again; it never touches Docker.
