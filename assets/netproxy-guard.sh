#!/system/bin/sh
SCRIPT_VERSION=7.1
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
LOGGING=/data/adb/netproxy.logging
LOG=/data/adb/netproxy-guard.log
PIDFILE=/data/adb/netproxy-guard.pid
PAUSE1=/data/adb/proxy-paused
PAUSE2=/sdcard/Download/FeiyuNetProxy/proxy-paused
MODE="$1"
[ "$MODE" = "version" ] && { echo "SCRIPT_VERSION=$SCRIPT_VERSION"; exit 0; }
BB=""
for b in /data/adb/ksu/bin/busybox /data/adb/ap/bin/busybox /data/adb/magisk/busybox /system/bin/busybox /system/xbin/busybox; do
  [ -x "$b" ] && BB="$b" && break
done
[ -n "$BB" ] || BB=$(command -v busybox 2>/dev/null)
run_to() {
  if [ -n "$BB" ]; then "$BB" timeout 8 "$@"; else timeout 8 "$@"; fi
}
fetch() {
  if [ -n "$BB" ]; then run_to "$BB" wget -q -T 6 -O /dev/null "$1"; else run_to wget -q -T 6 -O /dev/null "$1"; fi
}
log() { [ -f "$LOGGING" ] && [ "$(cat "$LOGGING" 2>/dev/null)" = "off" ] && return 0; if [ -f "$LOG" ] && [ "$(wc -c < "$LOG" 2>/dev/null || echo 0)" -gt 262144 ]; then tail -n 800 "$LOG" > "$LOG.tmp" 2>/dev/null && mv "$LOG.tmp" "$LOG"; fi; echo "$(date '+%F %T') $*" >> "$LOG"; }
api_key() { sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' /data/adb/netproxy/config/netproxy.json 2>/dev/null | head -n 1; }
api_post() {
  k=$(api_key)
  [ -n "$k" ] || { log "no-api-key"; return 1; }
  if [ -n "$BB" ]; then
    out=$("$BB" wget -q -T 20 -O - --header="Authorization: Bearer $k" --post-data="" "http://127.0.0.1:9090/api/v1/service/$1" 2>/dev/null)
    printf '%s' "$out" | grep -q '"ok":true' && return 0
    req="POST /api/v1/service/$1 HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    { printf '%b' "$req"; sleep 1; } | "$BB" timeout 20 "$BB" nc 127.0.0.1 9090 >/dev/null 2>&1
  else
    req="POST /api/v1/service/$1 HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $k\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    { printf '%b' "$req"; sleep 1; } | timeout 20 nc 127.0.0.1 9090 >/dev/null 2>&1
  fi
}
api_state() {
  k=$(api_key)
  [ -n "$k" ] || return 0
  if [ -n "$BB" ]; then
    "$BB" wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null
  else
    wget -q -T 8 -O - --header="Authorization: Bearer $k" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null
  fi
}
status() {
  fetch "http://www.baidu.com/" && echo "baidu=ok" || echo "baidu=fail"
  fetch "http://[2404:6800:4001:c03::64]/generate_204" && echo "google_ipv6=ok" || echo "google_ipv6=fail"
  if [ -f "$PIDFILE" ]; then
    p=$(cat "$PIDFILE" 2>/dev/null)
    if [ -n "$p" ] && kill -0 "$p" 2>/dev/null; then echo "guard=running"; else echo "guard=stopped"; fi
  else
    echo "guard=stopped"
  fi
}
if [ "$MODE" = "status" ]; then status; exit 0; fi
if [ "$MODE" != "daemon" ]; then exit 0; fi
if [ -f "$PIDFILE" ]; then
  p=$(cat "$PIDFILE" 2>/dev/null)
  if [ -n "$p" ] && kill -0 "$p" 2>/dev/null; then exit 0; fi
fi
echo $$ > "$PIDFILE"
trap 'rm -f "$PIDFILE"; exit 0' TERM INT
while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 5; done
last=0
while true; do
  if [ -f "$PAUSE1" ] || [ -f "$PAUSE2" ]; then sleep 10; continue; fi
  st=$(api_state)
  case "$st" in
    *'"state":"ready"'*|*'"state": "ready"'*) ;;
    *)
      now=$(date +%s)
      if [ $((now-last)) -ge 45 ]; then
        log "api-not-ready -> restart"
        api_post restart
        last=$now
        sleep 10
      fi
      sleep 10
      continue
      ;;
  esac
  if fetch "http://www.baidu.com/"; then
    if ! fetch "http://[2404:6800:4001:c03::64]/generate_204"; then
      sleep 3
      if ! fetch "http://[2404:6800:4001:c03::64]/generate_204"; then
        now=$(date +%s)
        if [ $((now-last)) -ge 180 ]; then
          log "foreign-failed -> restart"
          api_post restart
          last=$now
          sleep 15
          if fetch "http://[2404:6800:4001:c03::64]/generate_204"; then log "recovered"; else log "still-failed"; fi
        fi
      fi
    fi
  fi
  sleep 30
done
