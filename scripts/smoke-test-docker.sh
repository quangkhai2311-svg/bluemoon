#!/usr/bin/env bash
set -euo pipefail

# Smoke test cụm Docker Compose thật: Nginx + 2 node Spring Boot + MySQL 8 + Redis 7
BASE_URL="${BASE_URL:-http://localhost:8080}"
ADMIN_PASS="${BLUEMOON_ADMIN_PASSWORD:-admin12345}"

echo "[1/5] Kiểm tra /actuator/health và X-Request-Id..."
curl -fsS -D - "${BASE_URL}/actuator/health" | grep -iE "X-Request-Id|\"UP\""

echo "[2/5] Đăng nhập quản trị viên..."
TOKEN=$(curl -fsS -X POST "${BASE_URL}/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"tenDangNhap\":\"admin\",\"matKhau\":\"${ADMIN_PASS}\"}" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")
test -n "${TOKEN}" && echo "  OK (đã nhận JWT)"

echo "[3/5] Kiểm tra /actuator/metrics (yêu cầu quyền *:r) và /api/nhat-ky..."
curl -fsS "${BASE_URL}/actuator/metrics/hikaricp.connections.active" -H "Authorization: Bearer ${TOKEN}" >/dev/null
curl -fsS "${BASE_URL}/api/nhat-ky?page=0&size=5" -H "Authorization: Bearer ${TOKEN}" >/dev/null
echo "  OK"

echo "[4/5] Kiểm tra phân trang công nợ (/api/cong-no?page=0&size=100)..."
curl -fsS "${BASE_URL}/api/cong-no?page=0&size=100" -H "Authorization: Bearer ${TOKEN}" | grep -q "coTrangSau"
echo "  OK"

echo "[5/5] Kiểm tra rate-limit đăng nhập (HTTP 429)..."
STATUS=0
for i in $(seq 1 22); do
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X POST "${BASE_URL}/api/auth/login" \
    -H "Content-Type: application/json" \
    -d '{"tenDangNhap":"smoke_ratelimit","matKhau":"sai"}')
  if [ "$STATUS" = "429" ]; then break; fi
done
test "$STATUS" = "429" && echo "  OK (đã chặn bằng HTTP 429)"

echo "=== SMOKE TEST DOCKER PASS 100% ==="
