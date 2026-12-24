#!/usr/bin/env bash
set -euo pipefail

APP_NAME="GM-CT"
DEFAULT_SERVER_NAME="182.92.103.13"
REPOSITORY="https://github.com/xiaohua-Zhao/GM-CT.git"
PRODUCTION_BRANCH="master"
PROJECT_DIR="/opt/GM-CT"
DEPLOY_USER="gmct"
BACKEND_SERVICE="gmct-backend"
ENV_FILE="/etc/gmct/gmct.env"
NGINX_TEMPLATE="$PROJECT_DIR/deploy/nginx-gmct.conf.template"
NGINX_TARGET="/etc/nginx/conf.d/gmct.conf"

log() { printf '\n[%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*"; }
die() { printf '\n错误：%s\n' "$*" >&2; exit 1; }
require_root() { if [[ "${EUID}" -ne 0 ]]; then die "请使用 root 执行：sudo bash $0 ${1:-}"; fi; }

load_config() {
  [[ -f "$ENV_FILE" ]] || die "缺少环境配置文件：$ENV_FILE"
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
  export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-prod}"
  SERVER_NAME="${SERVER_NAME:-$DEFAULT_SERVER_NAME}"
}

validate_server_name() {
  local value="$1"
  [[ "$value" =~ ^[A-Za-z0-9._*-]+([[:space:]]+[A-Za-z0-9._*-]+)*$ ]] \
    || die "域名格式不合法：$value"
}

render_nginx_config() {
  [[ -f "$NGINX_TEMPLATE" ]] || die "缺少 Nginx 模板：$NGINX_TEMPLATE"
  local server_name="${SERVER_NAME:-$DEFAULT_SERVER_NAME}"
  validate_server_name "$server_name"
  sed "s|__SERVER_NAME__|$server_name|g" "$NGINX_TEMPLATE" > "$NGINX_TARGET"
  log "已生成 Nginx 配置：server_name=$server_name"
}

install_git() {
  if command -v git >/dev/null 2>&1; then log "Git 已安装：$(git --version)"; return; fi
  log "安装 Git"
  if command -v dnf >/dev/null 2>&1; then dnf install -y git
  elif command -v yum >/dev/null 2>&1; then yum install -y git
  else die "未找到 dnf 或 yum，请手动安装 Git"; fi
}

ensure_deploy_user() {
  if id -u "$DEPLOY_USER" >/dev/null 2>&1; then
    log "部署用户已存在：$DEPLOY_USER"
  else
    log "创建部署用户：$DEPLOY_USER"
    useradd --system --create-home --shell /bin/bash "$DEPLOY_USER"
  fi
  install -d -o "$DEPLOY_USER" -g "$DEPLOY_USER" -m 755 "$PROJECT_DIR"
}

update_code() {
  log "检查生产分支"
  local current_branch
  current_branch="$(runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" rev-parse --abbrev-ref HEAD)"
  [[ "$current_branch" == "$PRODUCTION_BRANCH" ]] || die "生产目录当前分支为 $current_branch，必须使用 $PRODUCTION_BRANCH"

  log "更新远程仓库地址"
  runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" remote set-url origin "$REPOSITORY"

  log "拉取 GitHub 最新代码"
  runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" fetch --prune origin
  runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" merge --ff-only "origin/$PRODUCTION_BRANCH"
  log "当前提交：$(runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" log -1 --oneline)"
}

init_server() {
  require_root init
  install_git
  ensure_deploy_user

  if [[ -d "$PROJECT_DIR/.git" ]]; then
    log "检测到已有 Git 仓库，执行安全更新"
    update_code
  elif [[ -z "$(find "$PROJECT_DIR" -mindepth 1 -maxdepth 1 -print -quit 2>/dev/null)" ]]; then
    log "克隆 master 生产分支"
    runuser -u "$DEPLOY_USER" -- git clone -b "$PRODUCTION_BRANCH" "$REPOSITORY" "$PROJECT_DIR"
  else
    die "$PROJECT_DIR 非空且不是 Git 仓库，请先检查目录内容"
  fi

  log "生产代码初始化完成"
  log "项目目录：$PROJECT_DIR"
  log "环境文件：$ENV_FILE"
  log "首次部署前请确认环境文件和管理员数据已准备完成"
}

check_build_tools() {
  command -v java >/dev/null 2>&1 || die "未安装 Java 17"
  command -v mvn >/dev/null 2>&1 || die "未安装 Maven"
  command -v npm >/dev/null 2>&1 || die "未安装 npm"
  log "Java：$(java -version 2>&1 | head -n 1)"
  log "Maven：$(mvn -version 2>/dev/null | head -n 1)"
  log "Node：$(node -v 2>/dev/null || true)"
  log "npm：$(npm -v)"
}

build_backend() {
  log "构建 Spring Boot 后端"
  runuser -u "$DEPLOY_USER" -- bash -lc "cd '$PROJECT_DIR' && mvn -f server/pom.xml clean package -DskipTests"
}

build_frontend() {
  log "安装并构建 Vue 前端"
  runuser -u "$DEPLOY_USER" -- bash -lc "cd '$PROJECT_DIR/web' && npm ci && npm run build"
}

service_exists() {
  systemctl cat "$BACKEND_SERVICE" >/dev/null 2>&1
}

restart_backend() {
  service_exists || die "未找到 systemd 服务：$BACKEND_SERVICE"
  log "重启后端服务：$BACKEND_SERVICE"
  systemctl restart "$BACKEND_SERVICE"
}

reload_nginx() {
  command -v nginx >/dev/null 2>&1 || die "未安装 Nginx"
  log "检查并重载 Nginx"
  nginx -t
  systemctl reload nginx
}

health_check() {
  log "执行健康检查"
  local ok=0
  for _ in $(seq 1 30); do
    if curl -fsS --max-time 3 http://127.0.0.1:8080/api/health >/tmp/gmct-health.json 2>/dev/null; then
      ok=1
      break
    fi
    sleep 2
  done
  if [[ "$ok" -ne 1 ]]; then
    if service_exists; then journalctl -u "$BACKEND_SERVICE" -n 120 --no-pager || true; fi
    die "后端健康检查失败"
  fi
  cat /tmp/gmct-health.json
  printf '\n'
}

deploy() {
  require_root deploy
  install_git
  ensure_deploy_user
  [[ -d "$PROJECT_DIR/.git" ]] || die "项目尚未初始化，请先执行：sudo bash $0 init"
  load_config
  update_code
  check_build_tools
  build_backend
  build_frontend
  render_nginx_config
  restart_backend
  reload_nginx
  health_check
  log "生产发布完成"
}

restart_server() {
  require_root restart
  load_config
  restart_backend
  health_check
  log "后端已重启并加载最新环境配置"
}

domain_server() {
  require_root domain
  [[ $# -eq 1 ]] || die "用法：sudo bash $0 domain 新域名"
  local new_domain="$1"
  validate_server_name "$new_domain"
  [[ -f "$ENV_FILE" ]] || die "缺少环境配置文件：$ENV_FILE"

  if grep -q '^SERVER_NAME=' "$ENV_FILE"; then
    sed -i "s|^SERVER_NAME=.*$|SERVER_NAME=$new_domain|" "$ENV_FILE"
  else
    printf '\nSERVER_NAME=%s\n' "$new_domain" >> "$ENV_FILE"
  fi

  chown root:gmct "$ENV_FILE"
  chmod 640 "$ENV_FILE"
  load_config
  render_nginx_config
  nginx -t
  systemctl reload nginx
  log "域名已更新：$new_domain"
}

config_server() {
  load_config
  log "当前生产配置"
  printf '环境文件：%s\n' "$ENV_FILE"
  printf '配置 Profile：%s\n' "$SPRING_PROFILES_ACTIVE"
  printf '访问域名：%s\n' "$SERVER_NAME"
  printf '数据库：%s@%s:%s/%s\n' "${DB_USERNAME:-}" "${DB_HOST:-127.0.0.1}" "${DB_PORT:-3306}" "${DB_NAME:-ct_gm}"
  printf '附件目录：%s\n' "${ATTACHMENT_ROOT:-}"
  printf '后端服务：%s\n' "$BACKEND_SERVICE"
  printf 'Nginx 配置：%s\n' "$NGINX_TARGET"
}

status_server() {
  log "运行状态"
  printf '项目目录：%s\n' "$PROJECT_DIR"
  if [[ -d "$PROJECT_DIR/.git" ]]; then
    printf '当前分支：%s\n' "$(runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" rev-parse --abbrev-ref HEAD)"
    printf '当前提交：%s\n' "$(runuser -u "$DEPLOY_USER" -- git -C "$PROJECT_DIR" log -1 --oneline)"
  else
    printf 'Git 仓库：未初始化\n'
  fi
  if [[ -f "$ENV_FILE" ]]; then config_server || true; fi
  systemctl status "$BACKEND_SERVICE" --no-pager 2>/dev/null || true
  systemctl status nginx --no-pager 2>/dev/null || true
}

usage() {
  cat <<EOF
$APP_NAME 服务器部署脚本

用法：
  sudo bash $0 init                 首次安装 Git、创建用户并拉取 master
  sudo bash $0 deploy               拉取最新 master、构建并发布
  sudo bash $0 restart              重启后端并加载最新环境配置
  sudo bash $0 domain 新域名        修改访问域名并重载 Nginx
  sudo bash $0 config               查看非敏感生产配置
  sudo bash $0 status               查看 Git、后端和 Nginx 状态
  sudo bash $0 help                 查看帮助

固定配置：
  仓库：$REPOSITORY
  分支：$PRODUCTION_BRANCH
  目录：$PROJECT_DIR
  用户：$DEPLOY_USER
  环境文件：$ENV_FILE
EOF
}

case "${1:-help}" in
  init) init_server ;;
  deploy) deploy ;;
  restart) restart_server ;;
  domain) shift; domain_server "$@" ;;
  config) config_server ;;
  status) status_server ;;
  help|-h|--help) usage ;;
  *) usage; die "未知参数：$1" ;;
esac