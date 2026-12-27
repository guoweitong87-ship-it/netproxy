package com.feiyu.netproxy;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;

/** 统一动效：Material 式减速缓动、短时长、小位移。按压缩放 0.96、入场淡入上移、结果条滑入。 */
final class Anim {
    private Anim() {}
    private static final DecelerateInterpolator EASE = new DecelerateInterpolator(2.2f);

    static int dp(View v, int d) {
        return (int) (d * v.getResources().getDisplayMetrics().density + 0.5f);
    }

    /** 按压回弹：按下 0.96，松开回 1。返回 false，不影响点击。 */
    static void press(View v) {
        if (v == null) return;
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    view.animate().cancel();
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).setInterpolator(EASE).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    view.animate().cancel();
                    view.animate().scaleX(1f).scaleY(1f).setDuration(170).setInterpolator(EASE).start();
                }
                return false;
            }
        });
    }

    /** 递归给所有 Button 和可点击的行加上按压缩放。 */
    static void pressAll(View root) {
        if (root == null) return;
        if (root instanceof Button) press(root);
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) pressAll(g.getChildAt(i));
        }
    }

    /** 淡入 + 从下 10dp 滑上。 */
    static void fadeUp(View v, long delay) {
        if (v == null) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(v, 10));
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay)
                .setDuration(280).setInterpolator(EASE).start();
    }

    /** 子视图依次入场。 */
    static void stagger(ViewGroup g) {
        if (g == null) return;
        for (int i = 0; i < g.getChildCount(); i++) {
            fadeUp(g.getChildAt(i), Math.min(i * 45L, 270L));
        }
    }

    /** 结果条滑入：透明度 0.2→1，上移 10dp→0。 */
    static void resultIn(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setAlpha(0.2f);
        v.setTranslationY(dp(v, 10));
        v.animate().alpha(1f).translationY(0f).setDuration(240).setInterpolator(EASE).start();
    }

    /** 轻脉冲，用于状态/数值刷新。 */
    static void pulse(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.animate().alpha(0.55f).setDuration(110).setInterpolator(EASE)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        v.animate().alpha(1f).setDuration(220).setInterpolator(EASE).start();
                    }
                }).start();
    }

    /** 递归给可点击的行（LinearLayout 之类的容器）也加按压缩放；按钮交给 pressAll。 */
    static void pressRows(View root) {
        if (root == null) return;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c.isClickable() && c instanceof ViewGroup && !(c instanceof Button)) press(c);
                pressRows(c);
            }
        }
    }
}
