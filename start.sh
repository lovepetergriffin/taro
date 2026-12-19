#!/usr/bin/env bash
#
# 玄学占卜平台（塔罗 + 六爻）一键启动 —— bash 版
#
# 适用：
#   - 本机 Git Bash（Windows）
#   - Linux 服务器（以后部署时用这个）
#   - macOS
#
# 用法：
#   ./start.sh                  # 一键启动（有 jar 直接跑 jar，没有就用 mvn）
#   ./start.sh --jar            # 强制用打包好的 jar 启动（部署用）
#   ./start.sh --no-browser     # 启动但不打开浏览器
#   ./start.sh --stop           # 只停止服务
#   ./start.sh --port=8082      # 换端口
#
# 停止：Ctrl + C（脚本会把服务一起收掉）
#
# 平台 Key（免费通道用）：
#   优先读环境变量 PLATFORM_API_KEY；没设就用 tarot-backend/src/main/resources/application.properties
#   里的 platform.api-key。部署时请用环境变量覆盖，别把生产 Key 留在仓库里。

set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND="$ROOT/tarot-backend"
FRONTEND="$ROOT/tarot-frontend"

PORT="${PORT:-8081}"
USE_JAR=0
STOP_ONLY=0
NO_BROWSER=0
SERVER_PID=""

# ---------- 输出 ----------
if [ -t 1 ]; then
  C_CYAN=$'\033[36m'; C_GREEN=$'\033[32m'; C_YELLOW=$'\033[33m'; C_RED=$'\033[31m'; C_GRAY=$'\033[90m'; C_OFF=$'\033[0m'
else
  C_CYAN=""; C_GREEN=""; C_YELLOW=""; C_RED=""; C_GRAY=""; C_OFF=""
fi
info()  { printf '  %s\n' "$1"; }
ok()    { printf '  %s[OK]%s %s\n' "$C_GREEN" "$C_OFF" "$1"; }
warn()  { printf '  %s[!]%s  %s\n' "$C_YELLOW" "$C_OFF" "$1"; }
die()   { printf '  %s[X]%s  %s\n' "$C_RED" "$C_OFF" "$1"; exit 1; }

usage() {
  sed -n '2,25p' "$0" | sed 's/^# \{0,1\}//'
}

# ---------- 参数 ----------
for arg in "$@"; do
  case "$arg" in
    --jar)        USE_JAR=1 ;;
    --stop)       STOP_ONLY=1 ;;
    --no-browser) NO_BROWSER=1 ;;
    --port=*)     PORT="${arg#*=}" ;;
    -h|--help)    usage; exit 0 ;;
    *)            die "不认识的参数：$arg（用 --help 看用法）" ;;
  esac
done

# ---------- 平台判定 ----------
UNAME="$(uname -s 2>/dev/null || echo unknown)"
case "$UNAME" in
  MINGW*|MSYS*|CYGWIN*) PLATFORM="windows" ;;
  Darwin)               PLATFORM="mac" ;;
  Linux)                PLATFORM="linux" ;;
  *)                    PLATFORM="unknown" ;;
esac

# ---------- 端口相关 ----------
port_pids() {
  if [ "$PLATFORM" = "windows" ]; then
    netstat -ano 2>/dev/null | grep -E ":${PORT}[[:space:]]+.*LISTENING" | awk '{print $NF}' | sort -u
  else
    if command -v lsof >/dev/null 2>&1; then
      lsof -ti:"$PORT" 2>/dev/null | sort -u
    else
      ss -ltnp 2>/dev/null | grep -E ":${PORT}[[:space:]]" | sed -n 's/.*pid=\([0-9]*\).*/\1/p' | sort -u
    fi
  fi
}

stop_port() {
  local pids
  pids="$(port_pids)"
  [ -z "$pids" ] && return 1
  for p in $pids; do
    warn "端口 $PORT 被 PID=$p 占用，正在停止…"
    if [ "$PLATFORM" = "windows" ]; then
      taskkill //F //PID "$p" >/dev/null 2>&1
    else
      kill -9 "$p" >/dev/null 2>&1
    fi
  done
  local i
  for i in $(seq 1 30); do
    sleep 0.3
    [ -z "$(port_pids)" ] && return 0
  done
  return 1
}

port_open() {
  if (exec 3<>"/dev/tcp/127.0.0.1/$PORT") 2>/dev/null; then
    exec 3>&- 2>/dev/null
    exec 3<&- 2>/dev/null
    return 0
  fi
  if command -v curl >/dev/null 2>&1; then
    curl -s -o /dev/null --max-time 2 "http://127.0.0.1:$PORT/" && return 0
  fi
  return 1
}

# ---------- JDK ----------
java_major() {
  local v
  v="$("$1" -version 2>&1 | head -1 | sed -n 's/.*version "\([^"]*\)".*/\1/p')"
  [ -z "$v" ] && { echo 0; return; }
  case "$v" in
    1.*) echo "${v#1.}" | cut -d. -f1 ;;
    *)   echo "${v%%.*}" ;;
  esac
}

find_java_home() {
  local candidates="" c major
  [ -n "${JAVA_HOME:-}" ] && candidates="$JAVA_HOME"

  case "$PLATFORM" in
    windows)
      candidates="$candidates /e/java/JDK11 /e/java/jdk-17.0.4.1 /e/java/JDK25 /c/Program Files/Java/latest"
      for d in /e/java/* /c/Program\ Files/Java/* /c/Program\ Files/Eclipse\ Adoptium/*; do
        [ -d "$d" ] && candidates="$candidates $d"
      done
      ;;
    mac)
      candidates="$candidates /Library/Java/JavaVirtualMachines/*/Contents/Home"
      ;;
    *)
      candidates="$candidates /usr/lib/jvm/*"
      ;;
  esac

  for c in $candidates; do
    [ -x "$c/bin/java" ] || continue
    major="$(java_major "$c/bin/java")"
    if [ "$major" -ge 11 ] 2>/dev/null; then
      echo "$c"
      return 0
    fi
  done
  return 1
}

# ---------- 打开浏览器 ----------
open_browser() {
  local url="$1"
  case "$PLATFORM" in
    windows) cmd //c start "" "$url" >/dev/null 2>&1 ;;
    mac)     open "$url" >/dev/null 2>&1 ;;
    *)       xdg-open "$url" >/dev/null 2>&1 ;;
  esac
}

# ---------- 收尾 ----------
cleanup() {
  trap - INT TERM
  if [ -n "$SERVER_PID" ] && kill -0 "$SERVER_PID" 2>/dev/null; then
    info "正在停止服务…"
    kill "$SERVER_PID" >/dev/null 2>&1
    wait "$SERVER_PID" 2>/dev/null
  fi
  # mvn 的子进程 java 有时不会被一起带走，兜底再按端口清一次
  stop_port >/dev/null 2>&1
  info "已退出"
}

printf '\n%s===== 玄学占卜平台 · 一键启动（bash） =====%s\n' "$C_CYAN" "$C_OFF"
printf '项目目录: %s\n' "$ROOT"
printf '运行环境: %s (%s)\n\n' "$PLATFORM" "$UNAME"

# ---------- 只停止 ----------
if [ "$STOP_ONLY" = "1" ]; then
  if stop_port; then ok "已停止端口 $PORT 上的服务"; else info "端口 $PORT 上本来就没有服务在跑"; fi
  printf '\n'
  exit 0
fi

# ---------- 1. 目录 ----------
printf '[1/5] 检查目录\n'
[ -d "$BACKEND" ]  || die "找不到后端目录：$BACKEND"
[ -f "$BACKEND/pom.xml" ] || die "后端目录里没有 pom.xml：$BACKEND"
ok "后端 $BACKEND"
if [ -d "$FRONTEND" ]; then
  ok "前端 $FRONTEND"
else
  warn "找不到前端目录：$FRONTEND（后端照常启动，但页面打不开）"
fi

# ---------- 2. JDK ----------
printf '[2/5] 定位 JDK 11+\n'
JHOME="$(find_java_home)" || die "没有找到 JDK 11 或更高版本。请安装 JDK 11+，或设置 JAVA_HOME 指向它。"
export JAVA_HOME="$JHOME"
ok "JDK $(java_major "$JHOME/bin/java")  ->  $JHOME"

if command -v java >/dev/null 2>&1; then
  pm="$(java_major "$(command -v java)")"
  if [ "$pm" -lt 11 ] 2>/dev/null; then
    warn "PATH 上的 java 是 $pm 版，已用 JAVA_HOME 覆盖，Maven 会用上面那个 JDK"
  fi
fi

# ---------- 3. Maven / jar ----------
printf '[3/5] 检查启动方式\n'
JAR_FILE=""
if [ -d "$BACKEND/target" ]; then
  JAR_FILE="$(ls -t "$BACKEND"/target/*.jar 2>/dev/null | grep -v 'original' | head -1)"
fi

if [ "$USE_JAR" = "1" ]; then
  [ -n "$JAR_FILE" ] || die "要 --jar 启动，但 $BACKEND/target 下没有 jar。先执行：cd tarot-backend && mvn clean package"
  ok "使用 jar：$(basename "$JAR_FILE")"
else
  if [ -n "$JAR_FILE" ]; then
    info "发现 jar（$(basename "$JAR_FILE")），仍用 mvn 启动；要跑 jar 加 --jar"
  fi
  command -v mvn >/dev/null 2>&1 || die "PATH 上找不到 mvn。请安装 Maven，或用 --jar 直接跑已打包的 jar。"
  ok "使用 mvn: $(command -v mvn)"
fi

# ---------- 4. 端口 ----------
printf '[4/5] 检查端口\n'
if [ -n "$(port_pids)" ]; then
  if stop_port; then ok "已腾出端口 $PORT"; else die "端口 $PORT 被占用且停不掉，请手动处理"; fi
else
  ok "端口 $PORT 空闲"
fi

# ---------- 5. 启动 ----------
printf '[5/5] 启动后端\n'
if [ -n "${PLATFORM_API_KEY:-}" ]; then
  info "已按环境变量注入 PLATFORM_API_KEY（免费通道）"
else
  info "PLATFORM_API_KEY 未设置 -> 使用 application.properties 里的默认 Key"
fi

if [ "$USE_JAR" = "1" ]; then
  ( cd "$BACKEND" && exec "$JAVA_HOME/bin/java" -jar "$JAR_FILE" ) &
else
  ( cd "$BACKEND" && exec mvn spring-boot:run ) &
fi
SERVER_PID=$!
trap cleanup INT TERM

info "等待服务就绪…"
WAITED=0
while [ "$WAITED" -lt 150 ]; do
  if port_open; then break; fi
  sleep 1
  WAITED=$((WAITED + 1))
  if [ $((WAITED % 15)) -eq 0 ]; then info "…已等待 ${WAITED} 秒"; fi
done

if ! port_open; then
  warn "等了 ${WAITED} 秒，端口 $PORT 还没起来，请看上面的日志找报错"
  cleanup
  exit 1
fi
ok "服务已就绪（用时 ${WAITED} 秒）"

URL="http://127.0.0.1:$PORT/"
if [ "$NO_BROWSER" = "1" ]; then
  info "已跳过打开浏览器。地址：$URL"
else
  open_browser "$URL"
  ok "已打开 $URL"
fi

printf '\n%s===== 启动完成 =====%s\n' "$C_CYAN" "$C_OFF"
printf '  首页  %s\n' "$URL"
printf '  塔罗  %starot.html\n' "$URL"
printf '  六爻  %sliuyao.html\n' "$URL"
printf '\n  %s按 Ctrl+C 停止服务%s\n\n' "$C_GRAY" "$C_OFF"

wait "$SERVER_PID"
