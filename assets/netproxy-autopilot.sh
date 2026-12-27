#!/system/bin/sh
# FeiyuNetProxy 常驻自动驾驶：开关标志在 /data/adb/netproxy-autopilot.on
# 每 30 秒查一次核心状态，非 ready 且未手动暂停就重启并记录。
SCRIPT_VERSION=7.1
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
FLAG=/data/adb/netproxy-autopilot.on
PIDFILE=/data/adb/netproxy-autopilot.pid
LOG=/data/adb/netproxy-autopilot.log
PAUSE1=/data/adb/proxy-paused
PAUSE2=/sdcard/Download/FeiyuNetProxy/proxy-paused
CONF=/data/adb/netproxy/config/netproxy.json
BB=""
for b in /data/adb/ksu/bin/busybox /data/adb/ap/bin/busybox /data/adb/magisk/busybox /system/bin/busybox /system/xbin/busybox; do
  [ -x "$b" ] && BB="$b" && break
done
[ -n "$BB" ] || BB=$(command -v busybox 2>/dev/null)
run_to() { if [ -n "$BB" ]; then "$BB" timeout 8 "$@"; else timeout 8 "$@"; fi; }
log() { if [ -f "$LOG" ] && [ "$(wc -c < "$LOG" 2>/dev/null || echo 0)" -gt 131072 ]; then tail -n 400 "$LOG" > "$LOG.tmp" && mv "$LOG.tmp" "$LOG"; fi; echo "$(date '+%F %T') $*" >> "$LOG" 2>/dev/null; }
api_key() { sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$CONF" 2>/dev/null | head -n 1; }
api_state() {
  k=$(api_key); [ -n "$k" ] || return 0
  if [ -n "$BB" ]; then
    run_to "$BB" wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null
  else
    run_to wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null
  fi
}
api_post() {
  k=$(api_key); [ -n "$k" ] || { log "no-api-key"; return 1; }
  if [ -n "$BB" ]; then
    out=$(run_to "$BB" wget -q -T 20 -O - --header="Authorization: Bearer $k" --post-data="" "http://127.0.0.1:9090/api/v1/service/$1" 2>/dev/null)
    printf '%s' "$out" | grep -q '"ok":true' && return 0
    req="POST /api/v1/service/$1 HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    { printf '%b' "$req"; sleep 1; } | "$BB" timeout 20 "$BB" nc 127.0.0.1 9090 >/dev/null 2>&1
  else
    out=$(run_to wget -q -T 20 -O - --header="Authorization: Bearer $k" --post-data="" "http://127.0.0.1:9090/api/v1/service/$1" 2>/dev/null)
    printf '%s' "$out" | grep -q '"ok":true' && return 0
    req="POST /api/v1/service/$1 HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    { printf '%b' "$req"; sleep 1; } | timeout 20 nc 127.0.0.1 9090 >/dev/null 2>&1
  fi
}
start_daemon() {
  if [ -f "$PIDFILE" ]; then
    p=$(cat "$PIDFILE" 2>/dev/null)
    [ -n "$p" ] && kill -0 "$p" 2>/dev/null && return 0
  fi
  (sh "$0" daemon >/dev/null 2>&1 &)
}
if [ "$1" = "version" ]; then echo "SCRIPT_VERSION=$SCRIPT_VERSION"; exit 0; fi
if [ "$1" = "on" ]; then echo 1 > "$FLAG"; start_daemon; exit 0; fi
if [ "$1" = "off" ]; then rm -f "$FLAG"; if [ -f "$PIDFILE" ]; then kill "$(cat "$PIDFILE" 2>/dev/null)" 2>/dev/null; fi; rm -f "$PIDFILE"; exit 0; fi
if [ "$1" = "status" ]; then if [ -f "$FLAG" ]; then echo "on"; else echo "off"; fi; exit 0; fi
if [ "$1" != "daemon" ]; then echo "usage: $0 daemon|on|off|status|version"; exit 0; fi
if [ -f "$PIDFILE" ]; then p=$(cat "$PIDFILE" 2>/dev/null); [ -n "$p" ] && kill -0 "$p" 2>/dev/null && exit 0; fi
echo $$ > "$PIDFILE"
trap 'rm -f "$PIDFILE"; exit 0' TERM INT
while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 5; done
log "autopilot started"
last=0
while true; do
  [ -f "$FLAG" ] || { log "flag off, exit"; rm -f "$PIDFILE"; exit 0; }
  if [ -f "$PAUSE1" ] || [ -f "$PAUSE2" ]; then sleep 15; continue; fi
  st=$(api_state)
  case "$st" in
    *'"state":"ready"'*|*'"state": "ready"'*) ;;
    *)
      now=$(date +%s)
      if [ $((now-last)) -ge 45 ]; then
        log "not-ready -> restart"
        api_post restart
        last=$now
        sleep 12
      fi
      ;;
  esac
  sleep 30
done
