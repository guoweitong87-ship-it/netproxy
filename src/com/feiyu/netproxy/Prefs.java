package com.feiyu.netproxy;

import android.content.Context;

/** App-local settings mirror; root files remain the source for the daemons. */
final class Prefs {
    private static final String NAME = "settings";
    private Prefs() {}

    private static android.content.SharedPreferences p(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static boolean has(Context c, String key) {
        return p(c).contains(key);
    }

    static boolean logging(Context c) {
        return p(c).getBoolean("logging", true);
    }

    static void setLogging(Context c, boolean on) {
        p(c).edit().putBoolean("logging", on).commit();
    }

    static boolean autoDetect(Context c) {
        return p(c).getBoolean("autoDetect", true);
    }

    static void setAutoDetect(Context c, boolean on) {
        p(c).edit().putBoolean("autoDetect", on).commit();
    }

    static boolean autopilot(Context c) {
        return p(c).getBoolean("autopilot", false);
    }

    static void setAutopilot(Context c, boolean on) {
        p(c).edit().putBoolean("autopilot", on).commit();
    }

    static boolean aiLogs(Context c) {
        return p(c).getBoolean("aiLogs", true);
    }

    static void setAiLogs(Context c, boolean on) {
        p(c).edit().putBoolean("aiLogs", on).commit();
    }

    static boolean aiSelfRepair(Context c) {
        return p(c).getBoolean("aiSelfRepair", true);
    }

    static void setAiSelfRepair(Context c, boolean on) {
        p(c).edit().putBoolean("aiSelfRepair", on).commit();
    }

    static boolean autoNode(Context c) {
        return p(c).getBoolean("autoNode", true);
    }

    static void setAutoNode(Context c, boolean on) {
        p(c).edit().putBoolean("autoNode", on).commit();
    }

    static boolean aiNetwork(Context c) {
        return p(c).getBoolean("aiNetwork", true);
    }

    static void setAiNetwork(Context c, boolean on) {
        p(c).edit().putBoolean("aiNetwork", on).commit();
    }

    static boolean aiRules(Context c) {
        return p(c).getBoolean("aiRules", false);
    }

    static void setAiRules(Context c, boolean on) {
        p(c).edit().putBoolean("aiRules", on).commit();
    }

    static boolean aiAdvanced(Context c) {
        return p(c).getBoolean("aiAdvanced", false);
    }

    static void setAiAdvanced(Context c, boolean on) {
        p(c).edit().putBoolean("aiAdvanced", on).commit();
    }
}
