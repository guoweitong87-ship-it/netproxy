#!/system/bin/sh
export PATH=/system/bin:/system/xbin:/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin
JAR=/data/local/tmp/adbtool.jar
LOG=/data/adb/toast.log
TEXT="$1"
if [ ! -f "$JAR" ]; then
  for src in /data/adb/adbtool.jar; do
    if [ -f "$src" ]; then cp "$src" "$JAR" 2>/dev/null; chmod 644 "$JAR" 2>/dev/null; break; fi
  done
fi
[ -f "$JAR" ] || { echo "toast: no adbtool.jar"; exit 1; }
try() {
  desc="$1"; shift
  out=$("$@" 2>&1); rc=$?
  if [ $rc -eq 0 ]; then echo "$(date '+%F %T') ok $desc" >> "$LOG"; return 0; fi
  echo "$(date '+%F %T') fail $desc rc=$rc $(printf '%s' "$out" | tr '\n' ' ' | cut -c1-300)" >> "$LOG"
  return 1
}
if command -v setpriv >/dev/null 2>&1; then
  try setpriv setpriv --reuid 2000 --regid 2000 --clear-groups env CLASSPATH="$JAR" app_process /system/bin com.adbtool.AdbTool toast "$TEXT" && exit 0
fi
try su2000 su 2000 -c "CLASSPATH=$JAR app_process /system/bin com.adbtool.AdbTool toast '$TEXT'" && exit 0
try sushell su shell -c "CLASSPATH=$JAR app_process /system/bin com.adbtool.AdbTool toast '$TEXT'" && exit 0
try suu su -u 2000 -c "CLASSPATH=$JAR app_process /system/bin com.adbtool.AdbTool toast '$TEXT'" && exit 0
try runas run-as com.android.shell sh -c "CLASSPATH=$JAR app_process /system/bin com.adbtool.AdbTool toast '$TEXT'" && exit 0
try direct env CLASSPATH="$JAR" app_process /system/bin com.adbtool.AdbTool toast "$TEXT" && exit 0
exit 1
