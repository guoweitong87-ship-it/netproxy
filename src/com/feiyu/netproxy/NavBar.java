package com.feiyu.netproxy;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

/** 底部导航栏：与 PagerLayout 联动，点击切页、滑动时同步高亮。 */
final class NavBar {
    private NavBar() {}

    static void bindPager(final Activity a, final PagerLayout pager) {
        int[] items = new int[] { R.id.navHome, R.id.navMore, R.id.navChat, R.id.navLog };
        int[] texts = new int[] { R.id.navHomeText, R.id.navMoreText, R.id.navChatText, R.id.navLogText };
        final int accent = ThemeManager.accent(a);
        final int muted = a.getResources().getColor(R.color.muted, a.getTheme());
        final ImageView[] ic = new ImageView[items.length];
        final TextView[] tx = new TextView[items.length];
        for (int i = 0; i < items.length; i++) {
            ic[i] = null;
            tx[i] = (TextView) a.findViewById(texts[i]);
        }
        for (int j = 0; j < tx.length; j++) {
            if (j == 2 && tx[j] != null) tx[j].setText(Characters.nickname(a));
        }
        pager.setOnPageChangedListener(new PagerLayout.OnPageChangedListener() {
            @Override public void onPageSelected(int index) {
                highlight(index, ic, tx, accent, muted);
            }
        });
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            View item = a.findViewById(items[i]);
            if (item == null) continue;
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { pager.setCurrentPage(idx, true); }
            });
        }
        highlight(pager.getCurrentPage(), ic, tx, accent, muted);
    }

    private static void highlight(int current, ImageView[] ic, TextView[] tx, int accent, int muted) {
        for (int i = 0; i < ic.length; i++) {
            boolean on = i == current;
            if (ic[i] != null && i != 2) ic[i].setColorFilter(on ? accent : muted);
            if (tx[i] != null) {
                tx[i].setTextColor(on ? accent : muted);
                tx[i].setTypeface(on ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
                if (on) {
                    tx[i].setBackgroundResource(R.drawable.bg_tab_active);
                    tx[i].setPadding(0, 0, 0, 4);
                } else {
                    tx[i].setBackground(null);
                    tx[i].setPadding(0, 0, 0, 0);
                }
            }
        }
    }
}
