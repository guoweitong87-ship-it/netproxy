#!/system/bin/sh
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
CFG=/data/adb/netproxy/config/netproxy.json
PAUSE1=/data/adb/proxy-paused
PAUSE2=/sdcard/Download/FeiyuNetProxy/proxy-paused
BB=""
for b in /data/adb/ksu/bin/busybox /data/adb/ap/bin/busybox /data/adb/magisk/busybox /system/bin/busybox /system/xbin/busybox; do
  [ -x "$b" ] && BB="$b" && break
done
[ -n "$BB" ] || BB=$(command -v busybox 2>/dev/null)
[ -n "$BB" ] || { echo "no busybox"; exit 1; }
KEY=$(sed -n 's/.*"secret"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$CFG" 2>/dev/null | head -n 1)
[ -n "$KEY" ] || { echo "no api key"; exit 1; }
api() {
  out=$("$BB" wget -q -T 20 -O - --header="Authorization: Bearer $KEY" --post-data="" "http://127.0.0.1:9090/api/v1/service/$1" 2>/dev/null)
  if [ -z "$out" ]; then
    req="POST /api/v1/service/$1 HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $KEY\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    out=$({ printf '%b' "$req"; sleep 1; } | "$BB" timeout 20 "$BB" nc 127.0.0.1 9090 2>/dev/null)
  fi
  printf '%s' "$out" | grep -q '"ok":true'
}
state() {
  out=$("$BB" wget -q -T 10 -O - --header="Authorization: Bearer $KEY" "http://127.0.0.1:9090/api/v1/service" 2>/dev/null)
  if [ -z "$out" ]; then
    req="GET /api/v1/service HTTP/1.1\r\nHost: 127.0.0.1:9090\r\nAuthorization: Bearer $KEY\r\nConnection: close\r\n\r\n"
    out=$({ printf '%b' "$req"; sleep 0.5; } | "$BB" timeout 10 "$BB" nc 127.0.0.1 9090 2>/dev/null)
  fi
  printf '%s' "$out" | sed -n 's/.*"state"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n 1
}
case "$1" in
  off)
    mkdir -p /sdcard/Download/FeiyuNetProxy 2>/dev/null
    touch "$PAUSE1" "$PAUSE2"
    if api stop; then echo "proxy=off"; else rm -f "$PAUSE1" "$PAUSE2"; echo "stop failed"; exit 1; fi
    ;;
  on)
    if api start; then rm -f "$PAUSE1" "$PAUSE2"; echo "proxy=on"; else echo "start failed"; exit 1; fi
    ;;
  status|"")
    echo "state=$(state)"
    if [ -f "$PAUSE1" ] || [ -f "$PAUSE2" ]; then echo "paused=yes"; else echo "paused=no"; fi
    ;;
  *) echo "usage: $0 on|off|status"; exit 2 ;;
esac
