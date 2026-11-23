#!/usr/bin/env bash
# =============================================================================
# up-local.sh —— 不用 Docker 的本地基础设施（compose 的等价替代）
#
#   ./up-local.sh          启动 MySQL(3308) + Redis(6381)，数据放在 ./data/ 下
#   ./up-local.sh status   查看状态
#   ./up-local.sh down     停止（保留数据）
#   ./up-local.sh clean    停止并删除 ./data/（下次启动重新初始化 + Flyway 重建表）
#
# 与 docker-compose.yml 的对齐关系（刻意保持一致，好让两条路可以互换）：
#   端口     3308 / 6381        一致
#   账号     root / root123456  一致
#   库       shop_db, shop_test 一致（建库在这里，建表仍然交给 Flyway）
#   Redis    appendonly + 512MB + allkeys-lru  一致
#   差异     MySQL 版本是本机 brew 的 9.6，compose 里是 8.4
#
# 为什么用 --no-defaults：本机 brew 的 MySQL 服务（3306，java-pro 在用）会读
# /opt/homebrew/etc/my.cnf；如果我们的实例也读它，datadir/port 就会串台。
# --no-defaults 让这套实例只认命令行参数，与已有服务完全隔离。
# =============================================================================
set -euo pipefail
cd "$(dirname "$0")"

DATA_DIR="$PWD/data"
MYSQL_DATA="$DATA_DIR/mysql"
MYSQL_SOCK="$DATA_DIR/mysql.sock"
MYSQL_PID="$DATA_DIR/mysql.pid"
MYSQL_ERR="$DATA_DIR/mysql-error.log"
REDIS_DIR="$DATA_DIR/redis"
REDIS_PID="$DATA_DIR/redis.pid"
REDIS_LOG="$DATA_DIR/redis.log"

MYSQL_PORT=3308
REDIS_PORT=6381
MYSQL_ROOT_PASSWORD=root123456

# ---- 定位 brew 安装的 mysql / redis 可执行文件 ----
MYSQL_HOME="${MYSQL_HOME:-/opt/homebrew/opt/mysql}"
MYSQLD="$MYSQL_HOME/bin/mysqld"
MYSQLCLI="$MYSQL_HOME/bin/mysql"
REDIS_BIN="$(command -v redis-server || echo /opt/homebrew/bin/redis-server)"
REDIS_CLI="$(command -v redis-cli || echo "$(dirname "$REDIS_BIN")/redis-cli")"

for b in "$MYSQLD" "$MYSQLCLI" "$REDIS_BIN"; do
  [ -x "$b" ] || { echo "❌ 找不到可执行文件: $b" >&2; echo "   请先 brew install mysql redis" >&2; exit 1; }
done

ACTION="${1:-up}"

stop_all() {
  if [ -f "$MYSQL_PID" ] && kill -0 "$(cat "$MYSQL_PID")" 2>/dev/null; then
    echo "▶ 停止 MySQL ($(cat "$MYSQL_PID"))"; kill "$(cat "$MYSQL_PID")" 2>/dev/null || true
    for _ in $(seq 1 30); do kill -0 "$(cat "$MYSQL_PID")" 2>/dev/null || break; sleep 1; done
  fi
  if [ -f "$REDIS_PID" ] && kill -0 "$(cat "$REDIS_PID")" 2>/dev/null; then
    echo "▶ 停止 Redis ($(cat "$REDIS_PID"))"; kill "$(cat "$REDIS_PID")" 2>/dev/null || true
  fi
  # 兜底：按端口找残留进程
  for p in "$MYSQL_PORT" "$REDIS_PORT"; do
    pid=$(lsof -nP -tiTCP:"$p" -sTCP:LISTEN 2>/dev/null | head -1 || true)
    [ -n "$pid" ] && { echo "▶ 清理端口 $p 上的残留进程 $pid"; kill "$pid" 2>/dev/null || true; }
  done
}

case "$ACTION" in
  down)   stop_all; echo "✅ 已停止（数据保留在 ./data）"; exit 0 ;;
  clean)  stop_all; rm -rf "$DATA_DIR"; echo "✅ 已停止并删除 ./data"; exit 0 ;;
  status)
    echo "MySQL : $(lsof -nP -iTCP:$MYSQL_PORT -sTCP:LISTEN >/dev/null 2>&1 && echo "运行中 (:$MYSQL_PORT)" || echo 未运行)"
    echo "Redis : $(lsof -nP -iTCP:$REDIS_PORT -sTCP:LISTEN >/dev/null 2>&1 && echo "运行中 (:$REDIS_PORT)" || echo 未运行)"
    exit 0 ;;
  up) ;;
  *) echo "用法: ./up-local.sh [up|down|clean|status]" >&2; exit 1 ;;
esac

mkdir -p "$DATA_DIR" "$REDIS_DIR"

# ======================= 1) Redis =======================
if lsof -nP -iTCP:$REDIS_PORT -sTCP:LISTEN >/dev/null 2>&1; then
  echo "▶ Redis 已在 :$REDIS_PORT 运行，跳过"
else
  echo "▶ 启动 Redis :$REDIS_PORT （数据目录 ./data/redis）"
  "$REDIS_BIN" \
    --port "$REDIS_PORT" \
    --dir "$REDIS_DIR" \
    --appendonly yes \
    --maxmemory 512mb \
    --maxmemory-policy allkeys-lru \
    --daemonize yes \
    --pidfile "$REDIS_PID" \
    --logfile "$REDIS_LOG"
  for _ in $(seq 1 20); do
    "$REDIS_CLI" -p "$REDIS_PORT" ping 2>/dev/null | grep -q PONG && break
    sleep 0.5
  done
fi

# ======================= 2) MySQL =======================
FIRST_INIT=0
if [ ! -d "$MYSQL_DATA/mysql" ]; then
  FIRST_INIT=1
  echo "▶ 首次初始化 MySQL 数据目录 ./data/mysql （--initialize-insecure = root 空密码，随后立即改密）"
  "$MYSQLD" --no-defaults --initialize-insecure \
    --basedir="$MYSQL_HOME" --datadir="$MYSQL_DATA" 2>>"$MYSQL_ERR"
fi

if lsof -nP -iTCP:$MYSQL_PORT -sTCP:LISTEN >/dev/null 2>&1; then
  echo "▶ MySQL 已在 :$MYSQL_PORT 运行，跳过"
else
  echo "▶ 启动 MySQL :$MYSQL_PORT （数据目录 ./data/mysql）"
  "$MYSQLD" --no-defaults \
    --basedir="$MYSQL_HOME" \
    --datadir="$MYSQL_DATA" \
    --port="$MYSQL_PORT" \
    --socket="$MYSQL_SOCK" \
    --pid-file="$MYSQL_PID" \
    --log-error="$MYSQL_ERR" \
    --mysqlx=OFF \
    --character-set-server=utf8mb4 \
    --collation-server=utf8mb4_0900_ai_ci \
    --default-time-zone='+08:00' \
    --max_connections=500 \
    --daemonize
  echo -n "▶ 等待 MySQL 就绪"
  for _ in $(seq 1 60); do
    if "$MYSQLCLI" --no-defaults --socket="$MYSQL_SOCK" -uroot -e "SELECT 1" >/dev/null 2>&1 \
       || "$MYSQLCLI" --no-defaults --socket="$MYSQL_SOCK" -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SELECT 1" >/dev/null 2>&1; then
      echo " ✅"; break
    fi
    echo -n "."; sleep 1
  done
fi

# ======================= 3) 账号 + 建库（幂等） =======================
echo "▶ 配置 root 密码与数据库"
if "$MYSQLCLI" --no-defaults --socket="$MYSQL_SOCK" -uroot -e "SELECT 1" >/dev/null 2>&1; then
  # 首次初始化后 root 还是空密码
  "$MYSQLCLI" --no-defaults --socket="$MYSQL_SOCK" -uroot <<SQL
ALTER USER 'root'@'localhost' IDENTIFIED BY '$MYSQL_ROOT_PASSWORD';
CREATE USER IF NOT EXISTS 'root'@'%' IDENTIFIED BY '$MYSQL_ROOT_PASSWORD';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'%' WITH GRANT OPTION;
FLUSH PRIVILEGES;
SQL
fi

"$MYSQLCLI" --no-defaults --socket="$MYSQL_SOCK" -uroot -p"$MYSQL_ROOT_PASSWORD" <<'SQL'
CREATE DATABASE IF NOT EXISTS shop_db   DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS shop_test DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_0900_ai_ci;
SQL

cat <<'EOF'

✅ 本地基础设施就绪（非 Docker）
   MySQL  localhost:3308   root / root123456   库: shop_db, shop_test
   Redis  localhost:6381   无密码             db0
   数据目录 ./data/（已 gitignore）

下一步： ./mvnw spring-boot:run
        或直接在 IDEA 里 Run ShopApplication（profile 默认 local，无需改动）
验收：  curl -s localhost:8090/api/v1/ping | jq .status
        open http://localhost:8090/swagger-ui.html
EOF
