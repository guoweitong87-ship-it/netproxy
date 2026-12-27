package com.feiyu.netproxy;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.util.TypedValue;

/** 主题管理：日间/夜间（自动/白天/夜间）+ 强调色预设。 */
final class ThemeManager {
    private ThemeManager() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("theme", Context.MODE_PRIVATE);
    }

    static String mode(Context c) {
        return p(c).getString("mode", "auto");
    }

    static String accentKey(Context c) {
        return p(c).getString("accent", "cyan");
    }

    static void setMode(Context c, String mode) {
        p(c).edit().putString("mode", mode).commit();
    }

    static void setAccent(Context c, String key) {
        p(c).edit().putString("accent", key).commit();
    }

    static String accentName(Context c) {
        String k = accentKey(c);
        if ("purple".equals(k)) return "purple";
        if ("pink".equals(k)) return "pink";
        if ("green".equals(k)) return "green";
        if ("amber".equals(k)) return "amber";
        return "cyan";
    }

    /** 预设强调色的实际色值（给主题选择器的小圆点用）。 */
    static int accentPreset(Context c, String key) {
        if ("purple".equals(key)) return c.getResources().getColor(R.color.accentPurple, c.getTheme());
        if ("pink".equals(key)) return c.getResources().getColor(R.color.accentPink, c.getTheme());
        if ("green".equals(key)) return c.getResources().getColor(R.color.accentGreen, c.getTheme());
        if ("amber".equals(key)) return c.getResources().getColor(R.color.accentAmber, c.getTheme());
        return c.getResources().getColor(R.color.accentCyan, c.getTheme());
    }

    static Context wrap(Context base) {
        String m = mode(base);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        if ("light".equals(m)) {
            cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        } else if ("dark".equals(m)) {
            cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
        }
        return base.createConfigurationContext(cfg);
    }

    static void apply(Activity a) {
        int style = R.style.ThemeAccent_Cyan;
        String k = accentName(a);
        if ("purple".equals(k)) style = R.style.ThemeAccent_Purple;
        else if ("pink".equals(k)) style = R.style.ThemeAccent_Pink;
        else if ("green".equals(k)) style = R.style.ThemeAccent_Green;
        else if ("amber".equals(k)) style = R.style.ThemeAccent_Amber;
        a.getTheme().applyStyle(style, true);
    }

    static int color(Context c, int resId) {
        return c.getResources().getColor(resId, c.getTheme());
    }

    static int accent(Context c) {
        TypedValue tv = new TypedValue();
        if (c.getTheme().resolveAttribute(R.attr.accentColor, tv, true)) return tv.data;
        return c.getResources().getColor(R.color.accent, c.getTheme());
    }
}
