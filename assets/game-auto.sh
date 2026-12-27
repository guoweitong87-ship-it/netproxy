#!/system/bin/sh
SCRIPT_VERSION=7.1
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
STATE=/data/adb/game-auto.state
PIDFILE=/data/adb/game-auto.pid
LIST=/data/adb/game-mode-games.txt
LOGGING=/data/adb/netproxy.logging
LOG=/data/adb/game-auto.log
STATUS=/data/adb/game-mode-status
PAUSE1=/data/adb/proxy-paused
PAUSE2=/sdcard/Download/FeiyuNetProxy/proxy-paused
MANUAL_OFF=/data/adb/game-auto.paused
AUTODETECT=/data/adb/game-auto.auto-detect
AUTONODE=/data/adb/game-auto.auto-node
CFG=/data/adb/netproxy/config/singbox/config.json
APIKEY_CFG=/data/adb/netproxy/config/netproxy.json
BB=""
for b in /data/adb/ksu/bin/busybox /data/adb/ap/bin/busybox /data/adb/magisk/busybox /system/bin/busybox /system/xbin/busybox; do
  [ -x "$b" ] && BB="$b" && break
done
[ -n "$BB" ] || BB=$(command -v busybox 2>/dev/null)
[ -n "$BB" ] || exit 1
SEC=$(awk '/"clash_api"/{f=1} f && /"secret"/{gsub(/^[^:]*:[[:space:]]*"|".*$/,""); print; exit}' "$CFG" 2>/dev/null)
[ -n "$SEC" ] || exit 1
log() { [ -f "$LOGGING" ] && [ "$(cat "$LOGGING" 2>/dev/null)" = "off" ] && return 0; if [ -f "$LOG" ] && [ "$(wc -c < "$LOG" 2>/dev/null || echo 0)" -gt 262144 ]; then tail -n 800 "$LOG" > "$LOG.tmp" 2>/dev/null && mv "$LOG.tmp" "$LOG"; fi; echo "$(date '+%F %T') $*" >> "$LOG"; }
toast_msg() { [ -f /data/adb/toast.sh ] || return 0; out=$(sh /data/adb/toast.sh "$1" 2>&1); [ -n "$out" ] && log "toast: $out"; }
clash_get() {
  out=$("$BB" wget -q -T 8 -O - --header="Authorization: Bearer $SEC" "http://127.0.0.1:9092/proxies/$1" 2>/dev/null)
  if [ -n "$out" ]; then printf '%s' "$out"; return; fi
  req="GET /proxies/$1 HTTP/1.1\r\nHost: 127.0.0.1:9092\r\nAuthorization: Bearer $SEC\r\nConnection: close\r\n\r\n"
  { printf '%b' "$req"; sleep 0.3; } | "$BB" timeout 8 "$BB" nc 127.0.0.1 9092 2>/dev/null
}
now_of() {
  clash_get "$1" | sed -n 's/.*"now"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n 1
}
api_post() {
  k=$(sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$APIKEY_CFG" 2>/dev/null | head -n 1)
  [ -n "$k" ] || return 1
  out=$("$BB" wget -q -T 20 -O - --header="Authorization: Bearer $k" --post-data="" "http://127.0.0.1:9090/api/v1/service/$1" 2>/dev/null)
  if [ -z "$out" ]; then
    req="POST /api/v1/service/$1 HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    out=$({ printf '%b' "$req"; sleep 1; } | "$BB" timeout 20 "$BB" nc 127.0.0.1 9090 2>/dev/null)
  fi
  printf '%s' "$out" | grep -q '"ok":true'
}
api_get_download() {
  k=$(sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$APIKEY_CFG" 2>/dev/null | head -n 1)
  [ -n "$k" ] || return 1
  out=$("$BB" wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null)
  if [ -z "$out" ]; then
    req="GET /api/v1/service HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nConnection: close\r\n\r\n"
    out=$({ printf '%b' "$req"; sleep 0.5; } | "$BB" timeout 8 "$BB" nc 127.0.0.1 9090 2>/dev/null)
  fi
  printf '%s' "$out" | sed -n 's/.*"download_total"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' | head -n 1
}
set_proxy() {
  name=$1
  body=$(printf '{"name":"%s"}' "$name")
  len=$(printf '%s' "$body" | wc -c | tr -d ' ')
  req="PUT /proxies/Proxy HTTP/1.1\r\nHost: 127.0.0.1:9092\r\nAuthorization: Bearer $SEC\r\nContent-Type: application/json\r\nContent-Length: $len\r\nConnection: close\r\n\r\n$body"
  out=$({ printf '%b' "$req"; sleep 0.3; } | "$BB" timeout 8 "$BB" nc 127.0.0.1 9092 2>/dev/null)
  echo "$out" | grep -q '204'
}
fastest_speed_node() {
  k=$(sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$APIKEY_CFG" 2>/dev/null | head -n 1)
  [ -n "$k" ] || return 0
  out=$("$BB" wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/policy-groups" 2>/dev/null)
  [ -n "$out" ] || return 0
  printf '%s' "$out" | tr '{' '\n' | grep '"type":"vless"' | sed -n 's/.*"tag":"\([^"]*\)".*"url_test_delay":\([0-9][0-9]*\).*/\2|\1/p' | sort -n | head -n 1 | sed 's/^[0-9]*|//'
}
select_policy() {
  group=$1; member=$2
  k=$(sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$APIKEY_CFG" 2>/dev/null | head -n 1)
  [ -n "$k" ] || return 1
  svc=$("$BB" wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null)
  [ -n "$svc" ] || return 1
  started=$(printf '%s' "$svc" | sed -n 's/.*"core_started_at_millis"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' | head -n 1)
  [ -n "$started" ] || return 1
  body=$(printf '{"group_tag":"%s","member_tag":"%s","core_started_at_millis":%s}' "$group" "$member" "$started")
  out=$("$BB" wget -q -T 15 -O - --header="Authorization: Bearer $k" --header="Content-Type: application/json" --post-data="$body" "http://127.0.0.1:9090/api/v1/policy-groups/select" 2>/dev/null)
  if [ -z "$out" ]; then
    len=$(printf '%s' "$body" | wc -c | tr -d ' ')
    req="POST /api/v1/policy-groups/select HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nContent-Type: application/json\r\nContent-Length: $len\r\nConnection: close\r\n\r\n$body"
    out=$({ printf '%b' "$req"; sleep 0.5; } | "$BB" timeout 15 "$BB" nc 127.0.0.1 9090 2>/dev/null)
  fi
  printf '%s' "$out" | grep -q '"ok":true'
}
optimize_speed() {
  if [ -f "$AUTONODE" ] && [ "$(cat "$AUTONODE" 2>/dev/null)" = "off" ]; then return 0; fi
  best=$(fastest_speed_node)
  [ -n "$best" ] || return 0
  cur=$(now_of Speed)
  [ "$cur" = "$best" ] && return 0
  if select_policy Speed "$best"; then log "auto speed -> $best"; fi
}
foreground_pkgs() {
  raw=$(dumpsys activity activities 2>/dev/null | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity|mFocusedApp' | head -20)
  pkgs=$(printf '%s\n' "$raw" | sed -n 's/.*u[0-9][0-9]* \([A-Za-z0-9._]*\)\/.*/\1/p' | sort -u)
  [ -n "$pkgs" ] || pkgs=$(printf '%s\n' "$raw" | sed -n 's/.* \([A-Za-z0-9._]*\)\/[A-Za-z0-9._$]*.*/\1/p' | sort -u)
  if [ -z "$pkgs" ]; then
    pkgs=$(dumpsys activity top 2>/dev/null | grep -E 'ACTIVITY|mResumedActivity' | sed -n 's/.* \([A-Za-z0-9._]*\)\/.*/\1/p' | sort -u)
  fi
  if [ -z "$pkgs" ]; then
    pkgs=$(dumpsys window windows 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | sed -n 's/.* \([A-Za-z0-9._]*\)\/.*/\1/p' | sort -u)
  fi
  printf '%s\n' "$pkgs"
}
is_game() {
  pkg=$1
  if [ -f "$LIST" ] && grep -qx "$pkg" "$LIST"; then return 0; fi
  if [ -f "$AUTODETECT" ] && [ "$(cat "$AUTODETECT" 2>/dev/null)" = "off" ]; then return 1; fi
  if dumpsys package "$pkg" 2>/dev/null | grep -qiE 'CATEGORY_GAME|appCategory[=: ]+game|category[=: ]+game'; then return 0; fi
  return 1
}
if [ "$1" != "daemon" ]; then
  if [ "$1" = "status" ] || [ "$1" = "lite" ]; then
    for p in $(foreground_pkgs); do echo "foreground=$p"; done
    if [ "$1" = "status" ]; then
      echo "proxy=$(now_of Proxy)"
      if [ -f "$STATE" ]; then echo "auto=on"; else echo "auto=off"; fi
    fi
    if [ -f "$PIDFILE" ] && kill -0 "$(cat "$PIDFILE")" 2>/dev/null; then echo "daemon=running"; else echo "daemon=stopped"; fi
    echo "script=$SCRIPT_VERSION"
  fi
  exit 0
fi
if [ -f "$PIDFILE" ]; then
  p=$(cat "$PIDFILE" 2>/dev/null)
  if [ -n "$p" ] && kill -0 "$p" 2>/dev/null; then exit 0; fi
fi
echo $$ > "$PIDFILE"
log "start pid=$$"
trap 'rm -f "$PIDFILE"; exit 0' TERM INT
while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 5; done
last=""
last_game=0
last_restart=0
last_opt=0
prev_dl=""
high_n=0
low_n=0
while true; do
  if [ -f "$PAUSE1" ] || [ -f "$PAUSE2" ]; then sleep 10; continue; fi
  cur=$(foreground_pkgs)
  if [ -z "$cur" ]; then sleep 5; continue; fi
  if [ "$cur" != "$last" ]; then
    last="$cur"
    last_game=0
    for p in $cur; do
      if is_game "$p"; then last_game=1; break; fi
    done
    log "fg: $(printf '%s' "$cur" | tr '\n' ' ')"
  fi
  if [ -f "$MANUAL_OFF" ]; then
    if [ "$last_game" = 0 ]; then
      rm -f "$MANUAL_OFF"
      log "manual off released"
    fi
    sleep 8
    continue
  fi
  if [ "$last_game" = 1 ]; then
    if [ ! -f "$STATE" ]; then
      c=$(now_of Proxy)
      now=$(date +%s)
      if [ -z "$c" ] && [ $((now-last_restart)) -ge 60 ]; then
        log "proxy api unavailable -> restart netproxy"
        api_post restart
        last_restart=$now
        sleep 10
        c=$(now_of Proxy)
      fi
      if [ "$c" = "Auto" ]; then
        t=$(now_of Auto)
        if [ -n "$t" ] && set_proxy "$t"; then
          printf '%s\n%s\n%s\n' "$c" "$t" latency > "$STATE"
          echo on > "$STATUS"
          prev_dl=""
          high_n=0
          low_n=0
          log "enter $last -> latency $t"
          toast_msg "游戏模式：已开启"
        fi
      elif [ -z "$c" ]; then
        log "enter skipped: proxy api unavailable"
      else
        log "enter skipped: proxy=$c"
      fi
    else
      phase=$(sed -n 3p "$STATE" 2>/dev/null)
      [ -n "$phase" ] || phase=fast
      target=$(sed -n 2p "$STATE" 2>/dev/null)
      c=$(now_of Proxy)
      if [ -n "$c" ] && [ "$c" = "$target" ]; then
        dl=$(api_get_download)
        case "$dl" in ''|*[!0-9]*) dl="" ;; esac
        if [ -n "$dl" ] && [ -n "$prev_dl" ] && [ "$dl" -ge "$prev_dl" ]; then
          rate=$(( (dl - prev_dl) / 8 ))
          if [ "$rate" -ge 500000 ]; then high_n=$((high_n+1)); else high_n=0; fi
          if [ "$rate" -le 100000 ]; then low_n=$((low_n+1)); else low_n=0; fi
          if [ "$phase" = "latency" ] && [ "$high_n" -ge 2 ]; then
            optimize_speed
            t=$(now_of Speed)
            [ -n "$t" ] || t=$(now_of Auto)
            if [ -n "$t" ] && set_proxy "$t"; then
              p=$(sed -n 1p "$STATE")
              printf '%s\n%s\n%s\n' "$p" "$t" fast > "$STATE"
              phase=fast
              high_n=0
              low_n=0
              log "download detected -> speed $t"
              toast_msg "游戏模式：检测到下载，已切高速节点"
            fi
          elif [ "$phase" = "fast" ] && [ "$low_n" -ge 2 ]; then
            t=$(now_of Auto)
            if [ -n "$t" ] && set_proxy "$t"; then
              p=$(sed -n 1p "$STATE")
              printf '%s\n%s\n%s\n' "$p" "$t" latency > "$STATE"
              phase=latency
              high_n=0
              low_n=0
              log "download idle -> latency $t"
              toast_msg "游戏模式：下载结束，切回低延迟节点"
            fi
          fi
        fi
        prev_dl=$dl
      fi
    fi
  elif [ -f "$STATE" ]; then
    prev=$(sed -n 1p "$STATE" 2>/dev/null)
    target=$(sed -n 2p "$STATE" 2>/dev/null)
    c=$(now_of Proxy)
    if [ "$c" = "$target" ]; then set_proxy "$prev"; fi
    rm -f "$STATE"
    echo off > "$STATUS"
    prev_dl=""
    high_n=0
    low_n=0
    log "leave $last -> restore $prev"
    toast_msg "游戏模式：已关闭"
  fi
  now=$(date +%s)
  if [ "$last_game" = 0 ] && [ $((now-last_opt)) -ge 300 ]; then
    optimize_speed
    last_opt=$now
  fi
  sleep 8
done
