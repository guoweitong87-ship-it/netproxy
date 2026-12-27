package com.feiyu.netproxy;

import android.app.Activity;
import android.content.DialogInterface;
import android.graphics.Color;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.Executor;

/** 节点面板：首页与更多功能共用。 */
final class NodePanel {
    private NodePanel() {}

    interface OnChanged { void run(); }

    static void show(final Activity a, final Executor exec) { show(a, exec, null); }

    static void show(final Activity a, final Executor exec, final OnChanged changed) {
        Toast.makeText(a, I18n.t(a, "读取节点列表…"), Toast.LENGTH_SHORT).show();
        exec.execute(new Runnable() {
            @Override public void run() {
                final NetProxyCore core = new NetProxyCore();
                final JSONArray nodes = core.autoNodes();
                final String cur = core.currentSelection();
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (a.isFinishing()) return;
                        final LinearLayout box = new LinearLayout(a);
                        box.setOrientation(LinearLayout.VERTICAL);
                        String[] sel = (cur == null ? "" : cur).split("\\|", -1);
                        final String curProxy = sel.length > 0 ? sel[0] : "";
                        final String curSpeed = sel.length > 2 ? sel[2] : "";
                        if (nodes.length() == 0) {
                            Toast.makeText(a, I18n.t(a, "读不到节点列表（NetProxy 未运行或 API 不可用）"), Toast.LENGTH_LONG).show();
                            return;
                        }
                        final android.app.Dialog dlg = FeiyuDialog.withBody(a, "节点面板",
                                I18n.t(a, "当前 Speed=") + (curSpeed.isEmpty() ? "—" : curSpeed)
                                        + "   Proxy=" + (curProxy.isEmpty() ? "—" : curProxy),
                                box, "刷新", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) { show(a, exec, changed); }
                                }, null, null, "关闭");
                        int pad = dp(a, 12), top = dp(a, 6);
                        for (int i = 0; i < nodes.length(); i++) {
                            final JSONObject n = nodes.optJSONObject(i);
                            if (n == null) continue;
                            final String tag = n.optString("tag", "");
                            int delay = n.optInt("delay", 0);
                            TextView row = new TextView(a);
                            row.setText((tag.equals(curSpeed) ? "● " : "  ") + tag + "   " + (delay > 0 ? delay + "ms" : "—"));
                            int dcol = delay <= 0 ? R.color.muted : (delay < 120 ? R.color.good : (delay < 250 ? R.color.warn : R.color.danger));
                            row.setTextColor(ThemeManager.color(a, tag.equals(curSpeed) ? R.color.accent : dcol));
                            row.setTextSize(13);
                            row.setBackgroundResource(R.drawable.bg_row);
                            row.setPadding(pad, dp(a, 10), pad, dp(a, 10));
                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = top;
                            row.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    dlg.dismiss();
                                    pickMode(a, exec, tag, changed);
                                }
                            });
                            box.addView(row, lp);
                        }
                    }
                });
            }
        });
    }

    private static void pickMode(final Activity a, final Executor exec, final String tag, final OnChanged changed) {
        LinearLayout opts = new LinearLayout(a);
        opts.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(a);
        t1.setText(I18n.t(a, "设为 Speed 节点"));
        t1.setTextColor(ThemeManager.accent(a));
        t1.setTextSize(14);
        t1.setBackgroundResource(R.drawable.bg_row);
        int pad = dp(a, 12);
        t1.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(a, 8);
        TextView t2 = new TextView(a);
        t2.setText(I18n.t(a, "设为 Proxy 节点"));
        t2.setTextColor(ThemeManager.color(a, R.color.text));
        t2.setTextSize(14);
        t2.setBackgroundResource(R.drawable.bg_row);
        t2.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = dp(a, 8);
        opts.addView(t1, lp);
        opts.addView(t2, lp2);
        final android.app.Dialog choose = FeiyuDialog.withBody(a, tag, null, opts,
                "取消", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d2, int w2) { }
                }, null, null, null);
        t1.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v2) {
                choose.dismiss();
                apply(a, exec, true, tag, changed);
            }
        });
        t2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v2) {
                choose.dismiss();
                apply(a, exec, false, tag, changed);
            }
        });
    }

    private static void apply(final Activity a, final Executor exec, final boolean speed, final String tag, final OnChanged changed) {
        exec.execute(new Runnable() {
            @Override public void run() {
                String msg;
                try {
                    NetProxyCore c = new NetProxyCore();
                    msg = speed ? c.setSpeedNode(tag) : c.setProxyNode(tag);
                } catch (Exception e) {
                    msg = "切换失败：" + e.getMessage();
                }
                final String out = I18n.tr(a, msg);
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (!a.isFinishing()) Toast.makeText(a, out, Toast.LENGTH_SHORT).show();
                        if (changed != null) changed.run();
                    }
                });
            }
        });
    }

    private static int dp(Activity a, int v) {
        return (int) (v * a.getResources().getDisplayMetrics().density + 0.5f);
    }
}
