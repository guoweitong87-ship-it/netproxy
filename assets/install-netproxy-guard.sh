#!/system/bin/sh
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
SCRIPT_DIR=$(cd "$(dirname "$0")" 2>/dev/null && pwd)
[ -n "$SCRIPT_DIR" ] || SCRIPT_DIR=/sdcard/Download/FeiyuNetProxy
SRC="$SCRIPT_DIR/netproxy-guard.sh"
DST=/data/adb/netproxy-guard.sh
BOOT=/data/adb/service.d/netproxy-guard.sh
mkdir -p /data/adb/service.d || exit 1
cp "$SRC" "$DST" || exit 1
chmod 755 "$DST"
cat > "$BOOT" <<'BOOTSCRIPT'
#!/system/bin/sh
(sleep 25; /system/bin/sh /data/adb/netproxy-guard.sh daemon >/dev/null 2>&1) &
BOOTSCRIPT
chmod 755 "$BOOT"
if [ -f /data/adb/netproxy-guard.pid ]; then
  kill "$(cat /data/adb/netproxy-guard.pid)" 2>/dev/null
  sleep 1
fi
if command -v nohup >/dev/null 2>&1; then
  nohup /system/bin/sh "$DST" daemon >/dev/null 2>&1 &
else
  (/system/bin/sh "$DST" daemon >/dev/null 2>&1 &)
fi
sleep 2
echo "installed"
