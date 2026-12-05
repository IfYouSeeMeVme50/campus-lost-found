#!/usr/bin/env bash
# 拉取 / 更新最新代码（macOS / Linux）
set -e

REPO="https://github.com/IfYouSeeMeVme50/campus-lost-found.git"
TARGET="${1:-$HOME/campus-lost-found}"

if [ -d "$TARGET/.git" ]; then
  echo "拉取最新代码：$TARGET"
  git -C "$TARGET" pull --ff-only
else
  echo "首次克隆到：$TARGET"
  git clone "$REPO" "$TARGET"
fi

echo "完成。本地启动：cd $TARGET && cp .env.example .env && docker compose -f deploy/docker-compose.yml up -d --build"
