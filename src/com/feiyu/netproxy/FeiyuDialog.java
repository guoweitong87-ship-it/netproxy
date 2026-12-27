package com.feiyu.netproxy;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.method.LinkMovementMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 统一的提示 / 确认 / 输入弹窗：深海底色圆角卡片 + 青色主按钮，替换系统默认 AlertDialog 外观。 */
final class FeiyuDialog {
    private static boolean keepOpen = false;
    /** 在确认回调里调用：空选等场景阻止弹窗自动关闭。 */
    static void keepOpen() { keepOpen = true; }
    private FeiyuDialog() {}

    private static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    private static int color(String hex) {
        return Color.parseColor(hex);
    }

    private static int color(Context c, int resId) {
        return c.getResources().getColor(resId, c.getTheme());
    }

    static Dialog confirm(final Activity a, String title, String message, String okText, final Runnable onOk) {
        return build(a, title, message, null, okText, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { onOk.run(); }
        }, null, null, "取消");
    }

    static Dialog danger(Activity a, String title, String message, String okText, final Runnable onOk) {
        Dialog d = build(a, title, message, null, okText, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface dd, int w) { onOk.run(); }
        }, null, null, "取消");
        return d;
    }


    static Dialog showRoot(Activity a, String title, String message, final Runnable onOk) {
        return build(a, title, message, null, "请求授权", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { onOk.run(); }
        }, null, null, "稍后");
    }

    static Dialog retry(Activity a, String title, String message, final Runnable onOk) {
        return build(a, title, message, null, "重试", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { onOk.run(); }
        }, null, null, "关闭");
    }



    static Dialog infoWithBody(Activity a, String title, View body) {
        return build(a, title, null, body, "关闭", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { d.dismiss(); }
        }, null, null, null);
    }

    static Dialog info(Activity a, String title, String message) {
        return build(a, title, message, null, "知道了", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { d.dismiss(); }
        }, null, null, null);
    }

    static Dialog withBody(Activity a, String title, String message, View body,
                           String okText, final DialogInterface.OnClickListener ok,
                           String neutralText, final DialogInterface.OnClickListener neutral,
                           String negativeText) {
        return build(a, title, message, body, okText, ok, neutralText, neutral, negativeText);
    }

    static EditText input(Activity a, String text, String hint, boolean multiLine) {
        EditText et = new EditText(a);
        et.setText(text == null ? "" : text);
        if (hint != null) et.setHint(hint);
        et.setTextColor(color(a, R.color.text));
        et.setHintTextColor(color(a, R.color.muted));
        et.setTextSize(13);
        et.setBackgroundResource(R.drawable.bg_input);
        int p = dp(a, 12);
        et.setPadding(p, p, p, p);
        if (multiLine) {
            et.setSingleLine(false);
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            et.setMinLines(4);
        }
        return et;
    }

    private static TextView label(Context c, String text, int sp, int colorValue, boolean medium) {
        TextView tv = new TextView(c);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(colorValue);
        if (medium) tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        tv.setLineSpacing(dp(c, 2), 1f);
        return tv;
    }

    private static Button button(Context c, String text, boolean primary) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(color(c, primary ? R.color.buttonText : R.color.text));
        b.setBackgroundResource(primary ? R.drawable.bg_button_primary : R.drawable.bg_button_secondary);
        b.setMinHeight(dp(c, 42));
        b.setMinimumHeight(dp(c, 42));
        b.setMinWidth(dp(c, 84));
        b.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        b.setGravity(Gravity.CENTER);
        b.setStateListAnimator(null);
        return b;
    }

    private static Dialog build(final Activity a, String title, String message, View body,
                                String okText, final DialogInterface.OnClickListener ok,
                                String neutralText, final DialogInterface.OnClickListener neutral,
                                String negativeText) {
        final Dialog d = new Dialog(a);
        // 无标题的系统对话框壳，内容全部自绘
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_dialog);
        int pad = dp(a, 22);
        root.setPadding(pad, dp(a, 20), pad, dp(a, 16));

        LinearLayout titleRow = new LinearLayout(a);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(a);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(ThemeManager.accent(a));
        dot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(a, 8), dp(a, 8));
        dotLp.rightMargin = dp(a, 8);
        titleRow.addView(dot, dotLp);
        titleRow.addView(label(a, title, 17, color(a, R.color.text), true));
        root.addView(titleRow);

        LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        if (message != null && !message.isEmpty()) {
            TextView msg = label(a, message, 13, color(a, R.color.muted), false);
            msg.setPadding(0, dp(a, 10), 0, 0);
            content.addView(msg);
        }
        if (body != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(a, 12);
            content.addView(body, lp);
        }
        if (content.getChildCount() > 0) {
            final int maxH = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.55f);
            ScrollView sv = new ScrollView(a) {
                @Override protected void onMeasure(int widthSpec, int heightSpec) {
                    super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST));
                }
            };
            sv.setFillViewport(false);
            sv.addView(content);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            root.addView(sv, lp);
        }

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);
        row.setPadding(0, dp(a, 16), 0, 0);
        final java.util.List<Button> buttons = new java.util.ArrayList<Button>();
        if (negativeText != null) {
            Button b = button(a, negativeText, false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { d.dismiss(); }
            });
            buttons.add(b);
        }
        if (neutralText != null && neutral != null) {
            Button b = button(a, neutralText, false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { neutral.onClick(d, 0); d.dismiss(); }
            });
            buttons.add(b);
        }
        if (okText != null && ok != null) {
            Button b = button(a, okText, true);
            b.setTag("feiyu_ok");
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    keepOpen = false;
                    ok.onClick(d, 0);
                    if (!keepOpen) d.dismiss();
                }
            });
            buttons.add(b);
        }
        if (buttons.size() >= 2) {
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(Gravity.END);
            for (int i = 0; i < buttons.size(); i++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) lp.topMargin = dp(a, 8);
                row.addView(buttons.get(i), lp);
            }
        } else {
            View spacer = new View(a);
            LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(0, 1);
            spLp.weight = 1;
            row.addView(spacer, spLp);
            if (buttons.size() == 1) row.addView(buttons.get(0), btnLp(a));
        }
        root.addView(row);

        d.setContentView(root);
        d.setCanceledOnTouchOutside(true);
        if (d.getWindow() != null) {
            Window w = d.getWindow();
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.9f),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.6f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        I18n.localize(a, root);
        d.show();
        try {
            root.setAlpha(0f);
            root.setScaleX(0.94f);
            root.setScaleY(0.94f);
            root.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(220)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        } catch (Exception ignored) {}
        return d;
    }

    private static LinearLayout.LayoutParams btnLp(Context c) {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
