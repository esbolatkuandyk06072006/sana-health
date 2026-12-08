#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="/Users/madina/Projects/sana-health"
export JAVA_HOME="$HOME/.local/dev/lib/jvm"
export PATH="$JAVA_HOME/bin:$HOME/.local/dev/bin:$PATH"

# 1. Start PostgreSQL if not running
if ! pg_isready -h 127.0.0.1 -p 5432 >/dev/null 2>&1; then
  pg_ctl -D "$HOME/.local/pgdata" -l "$HOME/.local/pgdata/logfile" start >/dev/null 2>&1 || true
  sleep 1
fi

# 2. Detect active Wi-Fi / Hotspot IP
IP=$(ipconfig getifaddr en0 2>/dev/null || ipconfig getifaddr en1 2>/dev/null || ifconfig | awk '/inet / && $2 != "127.0.0.1" {print $2; exit}')
if [ -z "${IP:-}" ]; then
  IP="127.0.0.1"
fi
URL="http://${IP}:8080"
MOBILE_URL="${URL}/mobile.html"

# 3. Start Sana server on 0.0.0.0:8080 if not already listening
if ! curl -sf "http://127.0.0.1:8080/api/v1/health" >/dev/null 2>&1; then
  nohup java -jar "$PROJECT_DIR/backend/target/sana-health-1.0.0.jar" \
    --server.address=0.0.0.0 \
    --server.port=8080 \
    --app.public-url="$URL" \
    >"$HOME/.local/sana-phone-server.log" 2>&1 &
  for i in {1..30}; do
    if curl -sf "http://127.0.0.1:8080/api/v1/health" >/dev/null 2>&1; then
      break
    fi
    sleep 0.5
  done
fi

# 4. Generate crisp QR Code PNG on Desktop using embedded Java (zero extra dependencies needed!)
QR_OUT="/Users/madina/Desktop/Sana_Phone_QR.png"
node -e '
const fs = require("fs");
const path = require("path");
let QRCode;
try {
  QRCode = require("/Users/madina/.gemini/antigravity/brain/1b2efc1f-aa9c-4cf8-b092-0acc2acfff1d/scratch/pptx-gen/node_modules/qrcode");
} catch (e) {
  console.error("qrcode module missing"); process.exit(1);
}
const url = process.argv[1];
const out = process.argv[2];
QRCode.toFile(out, url, {
  width: 900,
  margin: 4,
  color: { dark: "#0F172A", light: "#FFFFFF" }
}, (err) => {
  if (err) { console.error(err); process.exit(1); }
  console.log("QR READY:", out, "->", url);
});
' "$MOBILE_URL" "$QR_OUT"

echo ""
echo "=========================================="
echo "  Sana — Умная клиника готова для телефона!"
echo "  Установка (Android APK + iPhone): $MOBILE_URL"
echo "  Прямое скачивание Android APK:    ${URL}/Sana.apk"
echo "  QR-код: $QR_OUT"
echo "=========================================="
open "$QR_OUT"
