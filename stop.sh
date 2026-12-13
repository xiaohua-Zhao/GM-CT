#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# production_dispatch：Linux 生产服务器停止 systemd 后端服务。
MODE="${1:-auto}"
if [[ "$MODE" == "--production" || "$(uname -s)" == "Linux" && "$MODE" != "--local" ]]; then
  [[ "${EUID}" -eq 0 ]] || { echo "请使用 root 执行：sudo bash $0 --production"; exit 1; }
  # 停止服务不依赖 Git 仓库所有权和分支状态，确保异常情况下仍可紧急停止。
  if systemctl cat gmct-backend >/dev/null 2>&1; then
    systemctl stop gmct-backend
    echo "gmct-backend 已停止。"
  else
    echo "未找到 gmct-backend.service。"
  fi
  echo "Nginx 和 MySQL 未被 stop.sh 停止。"
  exit 0
fi

stop_port() {
  local port="$1"
  echo "正在检查端口 $port..."
  powershell.exe -NoProfile -Command "Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id \$_ -Force -ErrorAction SilentlyContinue; Write-Host ('Stopped port $port PID=' + \$_) }" || true
}

stop_port 8080
stop_port 5173
rm -f "$ROOT/.backend.pid" "$ROOT/.frontend.pid"

sleep 1
remaining="$(netstat -ano 2>/dev/null | grep -E '[:.](8080|5173)[[:space:]].*LISTENING' || true)"
if [[ -n "$remaining" ]]; then
  echo "以下端口仍被占用："
  echo "$remaining"
  exit 1
fi

echo "8080 和 5173 已停止。"
echo "MySQL57 保持运行，未被本脚本停止。"
