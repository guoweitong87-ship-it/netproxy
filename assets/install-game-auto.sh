#!/system/bin/sh
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
DIR=$(cd "$(dirname "$0")" 2>/dev/null && pwd)
[ -n "$DIR" ] || DIR=/sdcard/Download/FeiyuNetProxy
SRC="$DIR/game-auto.sh"
DST=/data/adb/game-auto.sh
JAR="$DIR/adbtool.jar"
TOAST=/data/adb/toast.sh
BOOT=/data/adb/service.d/game-auto.sh
LIST=/data/adb/game-mode-games.txt
STATUS=/data/adb/game-mode-status
mkdir -p /data/adb/service.d /data/local/tmp || exit 1
[ -f "$STATUS" ] || echo off > "$STATUS"
cp "$SRC" "$DST" || exit 1
chmod 755 "$DST"
if [ -f "$DIR/toast.sh" ]; then cp "$DIR/toast.sh" "$TOAST" || exit 1; chmod 755 "$TOAST"; fi
if [ -f "$DIR/game-mode.sh" ]; then cp "$DIR/game-mode.sh" /data/adb/game-mode.sh || exit 1; chmod 755 /data/adb/game-mode.sh; fi
if [ -f "$DIR/proxy-switch.sh" ]; then cp "$DIR/proxy-switch.sh" /data/adb/proxy-switch.sh || exit 1; chmod 755 /data/adb/proxy-switch.sh; fi
if [ -f "$JAR" ]; then
  cp "$JAR" /data/adb/adbtool.jar || exit 1
  chmod 644 /data/adb/adbtool.jar
  cp "$JAR" /data/local/tmp/adbtool.jar 2>/dev/null
  chmod 644 /data/local/tmp/adbtool.jar 2>/dev/null
fi
if [ ! -f "$LIST" ]; then
  cat > "$LIST" <<'GAMES'
com.roblox.client
com.gaijingames.wtm
GAMES
fi
cat > "$BOOT" <<'BOOTSCRIPT'
#!/system/bin/sh
(sleep 25; /system/bin/sh /data/adb/game-auto.sh daemon >/dev/null 2>&1) &
BOOTSCRIPT
chmod 755 "$BOOT"
if [ -f "$DIR/auto-rules.sh" ]; then
  cp "$DIR/auto-rules.sh" /data/adb/netproxy-auto-rules.sh || exit 1
  chmod 755 /data/adb/netproxy-auto-rules.sh
  cat > /data/adb/service.d/netproxy-auto-rules.sh <<'BOOTRULES'
#!/system/bin/sh
(sleep 35; /system/bin/sh /data/adb/netproxy-auto-rules.sh daemon >/dev/null 2>&1) &
BOOTRULES
  chmod 755 /data/adb/service.d/netproxy-auto-rules.sh
  if [ -f /data/adb/netproxy-auto-rules.pid ]; then
    kill "$(cat /data/adb/netproxy-auto-rules.pid)" 2>/dev/null
  fi
  (/system/bin/sh /data/adb/netproxy-auto-rules.sh daemon >/dev/null 2>&1 &)
fi
if [ -f "$DIR/netproxy-autopilot.sh" ]; then
  cp "$DIR/netproxy-autopilot.sh" /data/adb/netproxy-autopilot.sh || exit 1
  chmod 755 /data/adb/netproxy-autopilot.sh
  cat > /data/adb/service.d/netproxy-autopilot.sh <<'BOOTAP'
#!/system/bin/sh
(sleep 40; /system/bin/sh /data/adb/netproxy-autopilot.sh daemon >/dev/null 2>&1) &
BOOTAP
  chmod 755 /data/adb/service.d/netproxy-autopilot.sh
  if [ -f /data/adb/netproxy-autopilot.on ]; then
    if [ -f /data/adb/netproxy-autopilot.pid ]; then kill "$(cat /data/adb/netproxy-autopilot.pid 2>/dev/null)" 2>/dev/null; fi
    rm -f /data/adb/netproxy-autopilot.pid
    (/system/bin/sh /data/adb/netproxy-autopilot.sh daemon >/dev/null 2>&1 &)
  fi
fi
if [ -f /data/adb/game-auto.pid ]; then
  oldpid=$(cat /data/adb/game-auto.pid 2>/dev/null)
  if [ -n "$oldpid" ]; then
    kill "$oldpid" 2>/dev/null
    i=0
    while kill -0 "$oldpid" 2>/dev/null && [ $i -lt 6 ]; do sleep 1; i=$((i+1)); done
    kill -9 "$oldpid" 2>/dev/null
  fi
  rm -f /data/adb/game-auto.pid
fi
if command -v nohup >/dev/null 2>&1; then
  nohup /system/bin/sh "$DST" daemon >/dev/null 2>&1 &
else
  (/system/bin/sh "$DST" daemon >/dev/null 2>&1 &)
fi
sleep 2
cat > /data/adb/start-extras.sh <<'STARTSCRIPT'
#!/system/bin/sh
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
for name in netproxy-guard game-auto; do
  f=/data/adb/$name.sh
  p=/data/adb/$name.pid
  [ -f "$f" ] || continue
  pid=""; [ -f "$p" ] && pid=$(cat "$p" 2>/dev/null)
  if [ -z "$pid" ] || ! kill -0 "$pid" 2>/dev/null; then
    nohup /system/bin/sh "$f" daemon >/dev/null 2>&1 &
  fi
done
echo "started"
STARTSCRIPT
chmod 755 /data/adb/start-extras.sh
echo "installed"
if [ -f /data/adb/game-auto.pid ] && kill -0 "$(cat /data/adb/game-auto.pid)" 2>/dev/null; then echo "daemon=running"; else echo "daemon=stopped"; fi
echo "games list: $LIST"
if [ -f "$TOAST" ]; then
  if sh "$TOAST" "游戏模式提示已就绪" >/dev/null 2>&1; then echo "toast=ok"; else echo "toast=failed"; echo "toast log: /data/adb/toast.log"; fi
else
  echo "toast=missing"
fi
