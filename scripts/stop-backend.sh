#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PID_DIR="${ROOT}/.run/pids"

if [[ ! -d "${PID_DIR}" ]]; then
  echo "没有找到 ${PID_DIR}，服务可能不是由 start-backend.sh 启动的。"
  exit 0
fi

found=0
for pid_file in "${PID_DIR}"/*.pid; do
  [[ -e "${pid_file}" ]] || continue
  found=1
  name="$(basename "${pid_file}" .pid)"
  pid="$(cat "${pid_file}")"
  if kill -0 "${pid}" 2>/dev/null; then
    echo "停止 ${name} (pid ${pid}) ..."
    kill "${pid}" 2>/dev/null || true
  else
    echo "${name} 已停止"
  fi
  rm -f "${pid_file}"
done

if [[ "${found}" == "0" ]]; then
  echo "没有正在运行的服务记录。"
fi
