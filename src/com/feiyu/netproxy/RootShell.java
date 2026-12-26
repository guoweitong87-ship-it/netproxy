package com.feiyu.netproxy;

import java.io.File;

/** Finds whichever su binary the installed root manager exposes. */
final class RootShell {
    private RootShell() {}

    static String suPath() {
        String[] paths = new String[] {
                "/data/adb/ksu/bin/su",
                "/data/adb/ap/bin/su",
                "/data/adb/magisk/su",
                "/data/adb/apatch/bin/su",
                "/debug_ramdisk/su",
                "/sbin/su",
                "/system/bin/su",
                "/system/xbin/su"
        };
        for (String p : paths) {
            try { if (new File(p).exists()) return p; } catch (Exception ignored) {}
        }
        return "su";
    }

    static boolean granted(String output) {
        return output != null && (output.contains("uid=0") || output.contains("uid=0(root)"));
    }
}
