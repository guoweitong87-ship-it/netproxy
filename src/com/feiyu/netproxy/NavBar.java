package com.feiyu.netproxy;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.widget.ImageView;
import android.widget.TextView;
import android.view.View;

/** 底部导航栏：四页共用，当前页高亮。 */
final class NavBar {
    private NavBar() {}

    static void bind(final Activity a, int current) {
        Class<?>[] classes = new Class<?>[] { MainActivity.class, MoreActivity.class, ChatActivity.class, LogActivity.class };
        int[] items = new int[] { R.id.navHome, R.id.navMore, R.id.navChat, R.id.navLog };
        int[] icons = new int[] { R.id.navHomeIcon, R.id.navMoreIcon, R.id.navChatIcon, R.id.navLogIcon };
        int[] texts = new int[] { R.id.navHomeText, R.id.navMoreText, R.id.navChatText, R.id.navLogText };
        int accent = a.getResources().getColor(R.color.accent, a.getTheme());
        int muted = a.getResources().getColor(R.color.muted, a.getTheme());
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            View item = a.findViewById(items[i]);
            ImageView icon = (ImageView) a.findViewById(icons[i]);
            TextView label = (TextView) a.findViewById(texts[i]);
            if (item == null) continue;
            boolean on = i == current;
            if (icon != null) icon.setColorFilter(on ? accent : muted);
            if (label != null) label.setTextColor(on ? accent : muted);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (idx == current) return;
                    a.startActivity(new Intent(a, classes[idx]));
                    a.finish();
                }
            });
        }
    }
}
