#!/usr/bin/env bash
# Sao lưu MySQL ra tệp nén.
#   Docker Compose:   scripts/sao-luu.sh
#   MySQL cài thẳng:  DB_HOST=127.0.0.1 DB_USER=root DB_PASSWORD=... scripts/sao-luu.sh
# Tùy chọn: DB_NAME, SAO_LUU_DIR (mặc định ./sao-luu), GIU_NGAY (mặc định 30), chỉ xóa bản cũ sau khi bản mới đã xong.
set -euo pipefail
umask 077
GOI_TU="$PWD"
cd "$(dirname "$0")/.."
if [ -z "${DB_NAME:-}" ] && [ -f .env ]; then
  DB_NAME="$((grep -E '^DB_NAME=' .env || true) | tail -n 1 | cut -d= -f2- | tr -d '\r"'"'"'')"
fi
DB_NAME="${DB_NAME:-bluemoon}"
if [ -n "${SAO_LUU_DIR:-}" ]; then
  case "$SAO_LUU_DIR" in
    /*) ;;
    *) SAO_LUU_DIR="$GOI_TU/$SAO_LUU_DIR" ;;
  esac
else
  SAO_LUU_DIR="sao-luu"
fi
GIU_NGAY="${GIU_NGAY:-30}"
[[ "$GIU_NGAY" =~ ^[0-9]+$ ]] || { echo "GIU_NGAY phải là số ngày" >&2; exit 2; }
TUY_CHON=(--single-transaction --quick --routines --triggers --no-tablespaces --set-gtid-purged=OFF --default-character-set=utf8mb4)

xuat() {
  if [ -n "${DB_HOST:-}" ]; then
    MYSQL_PWD="${DB_PASSWORD:-}" mysqldump -h "$DB_HOST" -P "${DB_PORT:-3306}" -u "${DB_USER:-root}" "${TUY_CHON[@]}" "$DB_NAME"
  else
    docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot "$@"' sh "${TUY_CHON[@]}" "$DB_NAME"
  fi
}

mkdir -p "$SAO_LUU_DIR"
TEP="$SAO_LUU_DIR/$DB_NAME-$(date +%Y%m%d-%H%M%S).sql.gz"
trap 'rm -f "$TEP.tam"' EXIT
xuat | gzip > "$TEP.tam"
# mysqldump ghi dòng này sau cùng, thiếu nghĩa là tệp bị cụt
gzip -dc "$TEP.tam" | tail -n 1 | grep -q "Dump completed" || { echo "Bản sao lưu bị cụt" >&2; exit 1; }
mv "$TEP.tam" "$TEP"
find "$SAO_LUU_DIR" -maxdepth 1 -type f -name "$DB_NAME-*.sql.gz" -mtime "+$GIU_NGAY" -delete
echo "$TEP"
