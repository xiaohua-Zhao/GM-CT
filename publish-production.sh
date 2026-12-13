#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPOSITORY="https://github.com/xiaohua-Zhao/GM-CT.git"
PRODUCTION_BRANCH="master"
DEPLOY_USER="gmct"

log() { printf '\n[%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*"; }
die() { printf '\n错误：%s\n' "$*" >&2; exit 1; }

[[ "${EUID}" -eq 0 ]] || die "生产发布请使用 root：sudo ./publish-production.sh"

cd "$ROOT"

[[ -d .git ]] || die "当前目录不是 Git 仓库：$ROOT"
command -v git >/dev/null 2>&1 || die "未安装 Git"
command -v runuser >/dev/null 2>&1 || die "未安装 runuser"
id -u "$DEPLOY_USER" >/dev/null 2>&1 || die "部署用户不存在：$DEPLOY_USER"

run_git() { runuser -u "$DEPLOY_USER" -- git -C "$ROOT" "$@"; }

current_branch="$(run_git rev-parse --abbrev-ref HEAD)"
[[ "$current_branch" == "$PRODUCTION_BRANCH" ]] || die "生产发布只允许 $PRODUCTION_BRANCH 分支，当前为 $current_branch"

if ! run_git diff --quiet || ! run_git diff --cached --quiet; then
  die "工作区存在未提交修改，请先检查，禁止生产覆盖发布"
fi

log "校验远程仓库"
run_git remote set-url origin "$REPOSITORY"
run_git fetch --prune origin
run_git merge --ff-only "origin/$PRODUCTION_BRANCH"

log "调用 start.sh 执行生产构建与发布"
exec bash "$ROOT/start.sh" --production
