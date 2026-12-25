#!/usr/bin/env bash
# Khôi phục một bản sao lưu vào CSDL MỚI để kiểm tra, không ghi đè CSDL đang chạy.
#   scripts/khoi-phuc.sh sao-luu/bluemoon-20261222-020000.sql.gz bluemoon_thu
# Biến kết nối giống sao-luu.sh. Dùng thật: tắt app, đặt DB_NAME của app sang CSDL vừa khôi phục rồi chạy lại.
set -euo pipefail
TEP="${1:?Thiếu tệp sao lưu}"
DICH="${2:?Thiếu tên CSDL mới}"
case "$TEP" in
  /*) ;;
  *) TEP="$PWD/$TEP" ;;
esac
cd "$(dirname "$0")/.."
[[ "$DICH" =~ ^[A-Za-z0-9_]+$ ]] || { echo "Tên CSDL chỉ gồm chữ, số, dấu gạch dưới" >&2; exit 2; }
gzip -t "$TEP"

sql() {
  if [ -n "${DB_HOST:-}" ]; then
    MYSQL_PWD="${DB_PASSWORD:-}" mysql -h "$DB_HOST" -P "${DB_PORT:-3306}" -u "${DB_USER:-root}" --default-character-set=utf8mb4 "$@"
  else
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot --default-character-set=utf8mb4 "$@"' sh "$@"
  fi
}

# CREATE không có IF NOT EXISTS: trùng tên thì dừng, không đụng CSDL có sẵn
sql -e "CREATE DATABASE \`$DICH\` CHARACTER SET utf8mb4"
if [ -z "${DB_HOST:-}" ]; then
  # Tài khoản của app trong docker-compose chỉ có quyền trên CSDL ban đầu
  sql -e "GRANT ALL ON \`$DICH\`.* TO 'bluemoon'@'%'"
fi
gzip -dc "$TEP" | sql "$DICH"
sql "$DICH" -t -e "
  SELECT (SELECT COUNT(*) FROM ho) AS so_ho, (SELECT COUNT(*) FROM nhan_khau) AS so_nhan_khau,
         (SELECT COUNT(*) FROM lan_nop) AS so_phieu_thu,
         (SELECT COALESCE(SUM(so_da_thu), 0) FROM khoan_phai_thu) AS tong_da_thu,
         (SELECT MAX(CAST(version AS UNSIGNED)) FROM flyway_schema_history WHERE success) AS phien_ban_csdl"
echo "Đã khôi phục vào $DICH"
