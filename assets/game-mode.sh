#!/system/bin/sh
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
STATE=/data/adb/game-mode.prev
AUTO_STATE=/data/adb/game-auto.state
AUTO_PAUSE=/data/adb/game-auto.paused
STATUS=/data/adb/game-mode-status
CFG=/data/adb/netproxy/config/singbox/config.json
BB=""
for b in /data/adb/ksu/bin/busybox /data/adb/ap/bin/busybox /data/adb/magisk/busybox /system/bin/busybox /system/xbin/busybox; do
  [ -x "$b" ] && BB="$b" && break
done
[ -n "$BB" ] || BB=$(command -v busybox 2>/dev/null)
[ -n "$BB" ] || { echo "no busybox"; exit 1; }
SEC=$(awk '/"clash_api"/{f=1} f && /"secret"/{gsub(/^[^:]*:[[:space:]]*"|".*$/,""); print; exit}' "$CFG" 2>/dev/null)
[ -n "$SEC" ] || { echo "no clash secret"; exit 1; }
clash_get() {
  out=$("$BB" wget -q -T 8 -O - --header="Authorization: Bearer $SEC" "http://127.0.0.1:9092/proxies/$1" 2>/dev/null)
  if [ -n "$out" ]; then printf '%s' "$out"; return; fi
  req="GET /proxies/$1 HTTP/1.1\r\nHost: 127.0.0.1:9092\r\nAuthorization: Bearer $SEC\r\nConnection: close\r\n\r\n"
  { printf '%b' "$req"; sleep 0.3; } | "$BB" timeout 8 "$BB" nc 127.0.0.1 9092 2>/dev/null
}
now_of() {
  clash_get "$1" | sed -n 's/.*"now"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n 1
}
set_proxy() {
  name=$1
  body=$(printf '{"name":"%s"}' "$name")
  len=$(printf '%s' "$body" | wc -c | tr -d ' ')
  req="PUT /proxies/Proxy HTTP/1.1\r\nHost: 127.0.0.1:9092\r\nAuthorization: Bearer $SEC\r\nContent-Type: application/json\r\nContent-Length: $len\r\nConnection: close\r\n\r\n$body"
  out=$({ printf '%b' "$req"; sleep 0.3; } | "$BB" timeout 8 "$BB" nc 127.0.0.1 9092 2>/dev/null)
  echo "$out" | grep -q '204' || { echo "switch failed"; return 1; }
}
cur=$(now_of Proxy)
[ -n "$cur" ] || { echo "proxy state unavailable"; exit 1; }
case "$1" in
  on)
    rm -f "$AUTO_PAUSE"
    if [ -f "$AUTO_STATE" ]; then
      echo on > "$STATUS"
      echo "game mode already on (auto)"
      exit 0
    fi
    if [ -f "$STATE" ]; then echo "game mode already on: $(cat "$STATE") -> $cur"; exit 0; fi
    if [ "$cur" = "Auto" ]; then target=$(now_of Auto); else target="$cur"; fi
    [ -n "$target" ] || { echo "auto node unavailable"; exit 1; }
    printf '%s' "$cur" > "$STATE"
    if [ "$cur" != "$target" ]; then set_proxy "$target" || { rm -f "$STATE"; exit 1; }; fi
    echo on > "$STATUS"
    echo "game mode ON: pinned $target (exit restores $cur)"
    ;;
  off)
    touch "$AUTO_PAUSE"
    if [ -f "$AUTO_STATE" ]; then
      prev=$(sed -n 1p "$AUTO_STATE" 2>/dev/null)
      target=$(sed -n 2p "$AUTO_STATE" 2>/dev/null)
      if [ -n "$prev" ] && { [ -z "$target" ] || [ "$cur" = "$target" ]; }; then set_proxy "$prev" || exit 1; fi
      rm -f "$AUTO_STATE" "$STATE"
      echo off > "$STATUS"
      echo "game mode OFF: restored $prev"
    elif [ -f "$STATE" ]; then
      prev=$(cat "$STATE")
      set_proxy "$prev" || exit 1
      rm -f "$STATE"
      echo off > "$STATUS"
      echo "game mode OFF: restored $prev"
    else
      echo off > "$STATUS"
      echo "game mode already off"
    fi
    ;;
  status|"")
    if [ -f "$AUTO_STATE" ] || [ -f "$STATE" ]; then echo "game mode=on"; else echo "game mode=off"; fi
    echo "proxy=$cur"
    echo "auto=$(now_of Auto)"
    ;;
  *)
    echo "usage: $0 on|off|status"; exit 2
    ;;
esac
