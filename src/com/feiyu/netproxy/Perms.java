package com.feiyu.netproxy;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

/** 权限集中管理：通知权限（Android 13+）、root、应用列表可见性。 */
final class Perms {
    static final int REQ_NOTIF = 1001;

    private Perms() {}

    static boolean notifGranted(Context c) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    static void requestNotif(Activity a) {
        if (Build.VERSION.SDK_INT >= 33) {
            a.requestPermissions(new String[] { "android.permission.POST_NOTIFICATIONS" }, REQ_NOTIF);
        }
    }

    static boolean rootGranted() {
        String out = Extras.root("id");
        return out.contains("uid=0");
    }

    static String status(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append(I18n.t(c, "通知权限：")).append(notifGranted(c)
                ? I18n.t(c, "已授权") : I18n.t(c, Build.VERSION.SDK_INT >= 33 ? "未授权" : "系统无需"));
        sb.append("\n").append(I18n.t(c, "root 权限：")).append(rootGranted()
                ? I18n.t(c, "已授权") : I18n.t(c, "未授权"));
        sb.append("\n").append(I18n.t(c, "应用列表：已声明 QUERY_ALL_PACKAGES（安装即可见）"));
        sb.append("\n").append(I18n.t(c, "网络状态/前台识别：随 root 可用"));
        return sb.toString();
    }

    static boolean firstRunDone(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean("permOnboarded", false);
    }

    static void markFirstRunDone(Context c) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putBoolean("permOnboarded", true).commit();
    }
}
