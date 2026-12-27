#!/system/bin/sh
# FeiyuNetProxy 条件自动切换守护：按网络类型 / 时间段 / 电量执行 proxy or game 动作
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
SCRIPT_VERSION=7.0
CONF=/data/adb/netproxy-auto-rules.conf
LOG=/data/adb/netproxy-auto-rules.log
PIDFILE=/data/adb/netproxy-auto-rules.pid
MODEDIR=/data/adb/netproxy-auto-rules.state
mkdir -p "$MODEDIR" 2>/dev/null
log() { [ -f "$LOG" ] && [ "$(wc -c < "$LOG" 2>/dev/null || echo 0)" -gt 131072 ] && tail -n 400 "$LOG" > "$LOG.tmp" && mv "$LOG.tmp" "$LOG"; echo "$(date '+%F %T') $*" >> "$LOG" 2>/dev/null; }
val() { sed -n "s/^$1=//p" "$CONF" 2>/dev/null | head -n 1 | tr -d '\r'; }
act() {
  a="$1"
  case "$a" in
    proxy_on) sh /data/adb/proxy-switch.sh on >/dev/null 2>&1 ;;
    proxy_off) sh /data/adb/proxy-switch.sh off >/dev/null 2>&1 ;;
    game_on) sh /data/adb/game-mode.sh on >/dev/null 2>&1 ;;
    game_off) sh /data/adb/game-mode.sh off >/dev/null 2>&1 ;;
    *) return 1 ;;
  esac
}
fire() {
  key="$1"; action="$2"
  [ -n "$action" ] || return 0
  prev="$(cat "$MODEDIR/$key" 2>/dev/null)"
  [ "$prev" = "$action" ] && return 0
  echo "$action" > "$MODEDIR/$key"
  if [ "$(val dryrun)" = "1" ]; then log "dryrun $key -> $action"; return 0; fi
  if act "$action"; then log "rule $key -> $action"; else log "rule $key -> $action failed"; fi
}
if [ "$1" = "version" ]; then echo "SCRIPT_VERSION=$SCRIPT_VERSION"; exit 0; fi
if [ "$1" != "daemon" ]; then echo "usage: $0 daemon|version"; exit 0; fi
if [ -f "$PIDFILE" ]; then p=$(cat "$PIDFILE" 2>/dev/null); [ -n "$p" ] && kill -0 "$p" 2>/dev/null && exit 0; fi
echo $$ > "$PIDFILE"
trap 'rm -f "$PIDFILE"; exit 0' TERM INT
while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 5; done
while true; do
  if [ ! -f "$CONF" ] || [ "$(val enabled)" != "1" ]; then rm -rf "$MODEDIR"; rm -f "$MODEDIR"/* 2>/dev/null; sleep 30; continue; fi
  net=""
  if dumpsys connectivity 2>/dev/null | grep -qE 'WIFI|ETHERNET'; then net="wifi"; else net="cell"; fi
  [ "$net" = "wifi" ] && fire net "$(val wifi)" || fire net "$(val cell)"
  hhmm=$(date +%H%M); hs=$(val night_start | tr -d ':'); he=$(val night_end | tr -d ':')
  if [ -n "$hs" ] && [ -n "$he" ]; then
    if [ "$hs" -le "$he" ]; then in=$([ "$hhmm" -ge "$hs" ] && [ "$hhmm" -lt "$he" ] && echo 1); else in=$([ "$hhmm" -ge "$hs" ] || [ "$hhmm" -lt "$he" ] && echo 1); fi
    [ "$in" = "1" ] && fire night "$(val night)" || fire night ""
  fi
  lvl=$(dumpsys battery 2>/dev/null | sed -n 's/.*level:[[:space:]]*\([0-9]*\).*/\1/p' | head -n 1)
  lb=$(val lowbatt); [ -n "$lb" ] && [ -n "$lvl" ] && [ "$lvl" -le "$lb" ] && fire lowbatt "$(val lowbatt_action)" || fire lowbatt ""
  # 事件：连上指定 WiFi
  want_ssid=$(val wifi_ssid)
  if [ -n "$want_ssid" ]; then
    cur_ssid=$(dumpsys wifi 2>/dev/null | sed -n 's/.*SSID: "\([^"]*\)".*/\1/p' | head -n 1)
    [ "$cur_ssid" = "$want_ssid" ] && fire ssid "$(val wifi_ssid_action)" || fire ssid ""
  fi
  # 事件：打开指定应用（子串匹配包名）
  want_app=$(val app)
  if [ -n "$want_app" ]; then
    fg_app=$(dumpsys activity activities 2>/dev/null | grep -m1 -E 'mResumedActivity|topResumedActivity' | sed -n 's/.* \([A-Za-z0-9_.]*\)\/.*/\1/p')
    case "$fg_app" in *"$want_app"*) fire app "$(val app_action)" ;; *) fire app "" ;; esac
  fi
  # 事件：最近 DNS 解析失败次数
  dns_th=$(val dnsfail)
  if [ -n "$dns_th" ]; then
    dns_n=$(logcat -d -t 300 2>/dev/null | grep -c "Unable to resolve host")
    [ "$dns_n" -ge "$dns_th" ] && fire dnsfail "$(val dnsfail_action)" || fire dnsfail ""
  fi
  sleep 30
done
