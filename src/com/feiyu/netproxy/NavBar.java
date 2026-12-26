package com.feiyu.netproxy;

import android.app.Activity;
import android.content.Intent;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

/** 底部导航栏：四页共用，当前页高亮；切页带左右平移动画，并支持页面左右滑动切换。 */
final class NavBar {
    private NavBar() {}

    private static final Class<?>[] PAGES = new Class<?>[] { MainActivity.class, MoreActivity.class, ChatActivity.class, LogActivity.class };

    static void bind(final Activity a, final int current) {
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
                    go(a, current, idx);
                }
            });
        }
    }

    static void go(Activity a, int from, int to) {
        if (to < 0 || to >= PAGES.length || to == from) return;
        boolean right = to > from;
        a.startActivity(new Intent(a, PAGES[to]));
        a.overridePendingTransition(right ? R.anim.slide_in_right : R.anim.slide_in_left,
                right ? R.anim.slide_out_left : R.anim.slide_out_right);
        a.finish();
    }

    /** 页面左右滑动切换：fling 超过阈值即切到相邻页。 */
    static final class Swipe {
        private final GestureDetector gd;
        private final Activity act;
        private final int current;
        private boolean flinged;

        Swipe(Activity act, int current) {
            this.act = act;
            this.current = current;
            gd = new GestureDetector(act, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) { flinged = false; return true; }
                @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                    if (e1 == null || e2 == null) return false;
                    float dx = e2.getX() - e1.getX();
                    float dy = e2.getY() - e1.getY();
                    if (Math.abs(dx) > 90 && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                        int target = dx < 0 ? current + 1 : current - 1;
                        if (target >= 0 && target < PAGES.length) {
                            flinged = true;
                            go(act, current, target);
                            return true;
                        }
                    }
                    return false;
                }
            });
        }

        boolean touch(MotionEvent ev) {
            gd.onTouchEvent(ev);
            boolean hit = flinged;
            if (ev.getActionMasked() == MotionEvent.ACTION_UP || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) flinged = false;
            return hit;
        }
    }
}
