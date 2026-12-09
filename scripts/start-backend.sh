#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUN_DIR="${ROOT}/.run"
LOG_DIR="${RUN_DIR}/logs"
PID_DIR="${RUN_DIR}/pids"
VERSION="${WLT_VERSION:-2.0.0}"
JAVA_BIN="${JAVA_BIN:-java}"
MVN_BIN="${MVN_BIN:-}"
if [[ -z "${MVN_BIN}" ]]; then
  if [[ -x "${ROOT}/backend/mvnw" ]]; then
    MVN_BIN="${ROOT}/backend/mvnw"
  else
    MVN_BIN="mvn"
  fi
fi

mkdir -p "${LOG_DIR}" "${PID_DIR}"

if [[ -f "${ROOT}/.env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source "${ROOT}/.env"
  set +a
fi

if [[ -z "${JAVA_HOME:-}" || ! -x "${JAVA_HOME}/bin/java" ]]; then
  JAVA_HOME="$("${JAVA_BIN}" -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.home =/{print $2; exit}')"
  export JAVA_HOME
fi

if ! "${JAVA_BIN}" -version >/dev/null 2>&1; then
  echo "未找到 Java，请安装 JDK 17 或更高版本。" >&2
  exit 1
fi

BUILD_FLAG="${1:-}"
if [[ "${BUILD_FLAG}" == "--build" ]]; then
  echo "构建后端 ..."
  (cd "${ROOT}/backend" && "${MVN_BIN}" -DskipTests package)
fi

JARS=(
  "wlt-registry:8761"
  "wlt-user-service:9002"
  "wlt-product-service:9003"
  "wlt-order-service:9004"
  "wlt-content-service:9005"
  "wlt-auth-service:9001"
  "wlt-admin-service:9006"
  "wlt-gateway:9000"
)

for entry in "${JARS[@]}"; do
  name="${entry%%:*}"
  jar="${ROOT}/backend/${name}/target/${name}-${VERSION}.jar"
  if [[ ! -f "${jar}" ]]; then
    echo "缺少 ${jar}，先执行构建 ..."
    (cd "${ROOT}/backend" && "${MVN_BIN}" -DskipTests package)
    break
  fi
done

health() {
  curl -sf "http://localhost:$1/actuator/health" >/dev/null 2>&1
}

start_service() {
  local name="$1"
  local port="$2"
  if health "${port}"; then
    echo "  ${name} 已在 ${port} 端口运行，跳过"
    return 0
  fi
  local jar="${ROOT}/backend/${name}/target/${name}-${VERSION}.jar"
  echo "  启动 ${name} (${port}) ..."
  nohup "${JAVA_BIN}" -jar "${jar}" > "${LOG_DIR}/${name}.log" 2>&1 &
  echo $! > "${PID_DIR}/${name}.pid"
}

wait_health() {
  local name="$1"
  local port="$2"
  for _ in $(seq 1 90); do
    if health "${port}"; then
      echo "  ${name} UP"
      return 0
    fi
    sleep 1
  done
  echo "  ${name} 启动超时，最近日志：" >&2
  tail -n 30 "${LOG_DIR}/${name}.log" >&2 || true
  return 1
}

echo "启动注册中心 ..."
start_service "wlt-registry" 8761
wait_health "wlt-registry" 8761

echo "启动业务服务 ..."
for entry in "${JARS[@]:1}"; do
  name="${entry%%:*}"
  port="${entry##*:}"
  start_service "${name}" "${port}"
done

echo "等待服务就绪 ..."
failed=0
for entry in "${JARS[@]:1}"; do
  name="${entry%%:*}"
  port="${entry##*:}"
  wait_health "${name}" "${port}" || failed=1
done

cat <<INFO

我来投后端已启动
  用户端前端      http://localhost:5173   (需另行 pnpm dev:vue)
  运营后台前端    http://localhost:5174   (需另行 pnpm dev:react)
  API 网关        http://localhost:9000
  Eureka          http://localhost:8761
  Swagger         http://localhost:9001/swagger-ui.html 等
  日志目录        ${LOG_DIR}

停止服务：./scripts/stop-backend.sh
INFO

exit "${failed}"
