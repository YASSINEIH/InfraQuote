#!/usr/bin/env bash
# Checks a running compose stack. It uses up this machine's submit rate limit, so run it on a test stack.
set -euo pipefail
BASE="${BASE_URL:-http://localhost:${HTTP_PORT:-8080}}"
SCOPE='{"network":{"branchCount":2,"vlanSegmentation":true,"vpnTunnelCount":1,"firewallTier":"NGFW","managedWifi":false},
"systems":{"linuxServerCount":2,"windowsServerCount":1,"activeDirectoryRequired":true,"virtualizationCluster":false,"backupTier":"OFFSITE"},
"security":{"endpointCount":20,"siemMonitoring":true,"logRetentionDays":90,"socSla":"EXTENDED","vulnScanFrequency":"MONTHLY"}}'

fail() { echo "FAIL: $1" >&2; exit 1; }
ok() { echo "ok: $1"; }

headers=$(curl -fsS -D - -o /dev/null "$BASE/scope") || fail "SPA route /scope"
grep -qi '^content-security-policy:' <<<"$headers" || fail "missing Content-Security-Policy"
ok "site and security headers"

# The Origin header reproduces what a browser sends on a same-origin POST.
curl -fsS -H "Origin: $BASE" -H 'Content-Type: application/json' -d "$SCOPE" "$BASE/api/devis/preview" \
  | grep -q '"estimatedSetupCost"' || fail "preview through Nginx"
ok "preview"

for service in db backend frontend; do
  [ "$(docker compose exec -T "$service" id -u)" != "0" ] || fail "$service runs as root"
done
ok "non-root containers"

docker compose ps db --format '{{.Ports}}' | grep -q -- '->' && fail "database port is published"
ok "database not published"

codes=""
for _ in 1 2 3 4 5 6 7 8; do
  codes+=" $(curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' \
    -H "X-Forwarded-For: 203.0.113.$RANDOM" -d '{}' "$BASE/api/devis")"
done
grep -q 429 <<<"$codes" || fail "no rate limit on /api/devis:$codes"
ok "rate limit:$codes"
