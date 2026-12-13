#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BRANCH="$(git -C "$ROOT" rev-parse --abbrev-ref HEAD)"

case "$BRANCH" in
  master)
    PROFILE=prod
    ENV_FILE="${GMCT_ENV_FILE:-/etc/gmct/gmct.env}"
    ;;
  dev)
    PROFILE=dev
    ENV_FILE="$ROOT/deploy/.env.dev.local"
    ;;
  *)
    echo "当前分支 $BRANCH 不是允许的 master(生产) 或 dev(测试) 分支。"
    exit 1
    ;;
esac

if [[ ! -f "$ENV_FILE" ]]; then
  echo "缺少环境配置文件：$ENV_FILE"
  exit 1
fi

if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
fi

export SPRING_PROFILES_ACTIVE="$PROFILE"

if [[ -z "${JWT_SECRET:-}" && -s "$ROOT/.jwt-secret.local" ]]; then
  JWT_SECRET="$(tr -d '\r\n' < "$ROOT/.jwt-secret.local")"
  export JWT_SECRET
fi

JAR="${JAR_PATH:-$ROOT/server/target/fashion-mgmt-server-1.0.0-SNAPSHOT.jar}"
if [[ ! -f "$JAR" ]]; then
  echo "未找到 JAR：$JAR"
  echo "请先执行：cd server && mvn clean package -DskipTests"
  exit 1
fi

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
  JAVA_BIN="$JAVA_HOME/bin/java"
else
  JAVA_BIN="$(command -v java || true)"
fi
if [[ -z "$JAVA_BIN" ]]; then
  echo "未找到 Java，请配置 JAVA_HOME 或 PATH。"
  exit 1
fi

echo "启动分支：$BRANCH"
echo "Spring Profile：$PROFILE"
echo "数据库：${DB_USERNAME:-未配置}@${DB_HOST:-127.0.0.1}:${DB_PORT:-3306}/${DB_NAME:-ct_gm}"
exec "$JAVA_BIN" -jar "$JAR" --spring.profiles.active="$PROFILE"