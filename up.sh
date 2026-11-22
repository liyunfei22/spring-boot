#!/usr/bin/env bash
# =============================================================================
# 一键拉起 shop 基础设施（MySQL 3308 + Redis 6381），并等到 healthcheck 通过
#
#   ./up.sh          启动中间件
#   ./up.sh down     停止（保留数据）
#   ./up.sh clean    停止并删除数据卷（下次启动 Flyway 会重新建表）
#   ./up.sh status   查看状态
# =============================================================================
set -euo pipefail
cd "$(dirname "$0")"

# ---- 找到可用的 docker 命令（本机 PATH 里不一定有）----
find_docker() {
  for c in docker /usr/local/bin/docker /Applications/Docker.app/Contents/Resources/bin/docker \
           "$HOME/.docker/bin/docker" "$HOME/.orbstack/bin/docker"; do
    if [ -x "$c" ] && command -v "$c" >/dev/null 2>&1; then echo "$c"; return 0; fi
  done
  return 1
}

DOCKER="$(find_docker || true)"
if [ -z "${DOCKER}" ]; then
  echo "❌ 找不到 docker 命令。请先安装/启动 Docker Desktop。" >&2
  exit 1
fi
COMPOSE="$DOCKER compose"

ACTION="${1:-up}"
case "$ACTION" in
  down)   $COMPOSE down;                 exit 0 ;;
  clean)  $COMPOSE down -v;              exit 0 ;;
  status) $COMPOSE ps;                   exit 0 ;;
  up)     ;; # 继续往下
  *) echo "用法: ./up.sh [up|down|clean|status]" >&2; exit 1 ;;
esac

# ---- 端口占用预检：避免和 java-pro(3306/6379)、java_admin(3307/6380) 打架 ----
for p in 3308 6381; do
  if lsof -nP -iTCP:"$p" -sTCP:LISTEN >/dev/null 2>&1; then
    echo "❌ 端口 $p 已被占用：" >&2
    lsof -nP -iTCP:"$p" -sTCP:LISTEN | head -3 >&2
    exit 1
  fi
done

# ---- 守护进程检查 ----
if ! $DOCKER info >/dev/null 2>&1; then
  echo "❌ Docker 守护进程未运行。请先启动 Docker Desktop（点图标），然后重试 ./up.sh" >&2
  exit 1
fi

echo "▶ 启动 mysql:8.4 (3308) + redis:7.4 (6381) ..."
$COMPOSE up -d

echo "▶ 等待 healthcheck 通过（最多 120s）..."
for i in $(seq 1 60); do
  status=$($COMPOSE ps --format '{{.Service}} {{.Health}}' 2>/dev/null || true)
  unhealthy=$(echo "$status" | grep -v healthy | grep -c . || true)
  if [ "$unhealthy" -eq 0 ] && [ -n "$status" ]; then
    echo "✅ 全部就绪："
    echo "$status" | sed 's/^/     /'
    cat <<'EOF'

  MySQL  localhost:3308   root / root123456   库: shop_db, shop_test
  Redis  localhost:6381   无密码             db0
  下一步： ./mvnw spring-boot:run   然后打开 http://localhost:8090/swagger-ui.html
EOF
    exit 0
  fi
  sleep 2
done

echo "⚠️ 等待超时，当前状态：" >&2
$COMPOSE ps >&2
$COMPOSE logs --tail=30 >&2
exit 1
