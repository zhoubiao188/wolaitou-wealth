#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MYSQL_HOST="${MYSQL_HOST:-127.0.0.1}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
MYSQL_USER="${MYSQL_USER:-root}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:-}"

if ! command -v mysql >/dev/null 2>&1; then
  echo "未找到 mysql 客户端，请先安装 MySQL 8。" >&2
  exit 1
fi

if [[ -n "${MYSQL_PASSWORD}" ]]; then
  export MYSQL_PWD="${MYSQL_PASSWORD}"
fi

echo "创建 wlt_user / wlt_product / wlt_order / wlt_content ..."
mysql -h "${MYSQL_HOST}" -P "${MYSQL_PORT}" -u "${MYSQL_USER}" < "${ROOT}/db/init.sql"
echo "完成。各服务的表结构会在首次启动时由 Flyway 自动创建并写入演示数据。"
