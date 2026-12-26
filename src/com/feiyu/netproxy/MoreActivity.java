package com.feiyu.netproxy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 7.x 更多功能页：自动切换 / 分应用直连 / 延迟历史 / 导入导出 / 回滚 / 对比 / 更新 / 缓存 / 版本。 */
public class MoreActivity extends Activity {
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private TextView result;
    private TextView cacheHint, versionHint, updateHint, exportHint, txtDevMode;
    private View rowEditNet, rowEditSing, rowDevRules, rowDevSchedules, rowDevDelays;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_more);
        result = (TextView) findViewById(R.id.txtMoreResult);
        cacheHint = (TextView) findViewById(R.id.txtCacheHint);
        versionHint = (TextView) findViewById(R.id.txtVersionHint);
        updateHint = (TextView) findViewById(R.id.txtUpdateHint);
        exportHint = (TextView) findViewById(R.id.txtExportHint);

        findViewById(R.id.btnMoreBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.rowRules).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editRules(); }
        });
        findViewById(R.id.rowDirect).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editDirectApp(); }
        });
        findViewById(R.id.rowDelays).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showInfo("节点延迟历史", Extras.delayReport(MoreActivity.this)); }
        });
        findViewById(R.id.rowRollback).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("一键回滚配置", "会用 .bak 覆盖当前的 netproxy.json 和 sing-box 配置并重启 NetProxy。确认吗？", new Runnable() {
                    @Override public void run() {
                        MoreActivity.this.run("一键回滚", new Callable<String>() {
                            @Override public String call() { return Extras.rollback(MoreActivity.this); }
                        });
                    }
                });
            }
        });
        findViewById(R.id.rowDiffNet).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showInfo("配置对比 · netproxy.json", Extras.diffConfig(MoreActivity.this, "net")); }
        });
        findViewById(R.id.rowDiffSing).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showInfo("配置对比 · sing-box", Extras.diffConfig(MoreActivity.this, "sing")); }
        });
        findViewById(R.id.rowExport).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("导出游戏列表", new Callable<String>() {
                    @Override public String call() { return Extras.exportGames(MoreActivity.this); }
                });
            }
        });
        findViewById(R.id.rowImport).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("导入游戏列表", "会从 game-list.txt 读取包名并覆盖当前列表。继续吗？", new Runnable() {
                    @Override public void run() {
                        MoreActivity.this.run("导入游戏列表", new Callable<String>() {
                            @Override public String call() { return Extras.importGames(MoreActivity.this); }
                        });
                    }
                });
            }
        });
        findViewById(R.id.rowCache).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String at = Extras.cachedAt(MoreActivity.this);
                showInfo("状态缓存", at.isEmpty() ? "还没有缓存" : Extras.cachedState(MoreActivity.this) + "\n记录于 " + at);
            }
        });
        findViewById(R.id.rowVersion).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String ver = "";
                try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
                String sv = Extras.scriptVersion(MoreActivity.this);
                String mem = Extras.aiMemory(MoreActivity.this);
                showInfo("脚本版本 / AI 记忆",
                        "App v" + ver + "\n后台脚本 v" + (sv.isEmpty() ? "未知（点安装/更新后台组件）" : sv)
                                + "\n\nAI 记忆：" + (mem.isEmpty() ? "（空）" : mem));
            }
        });
        findViewById(R.id.rowUpdate).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkUpdateDialog(); }
        });
        findViewById(R.id.rowKernel).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showKernelDialog(); }
        });
        findViewById(R.id.rowPerms).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPermsDialog(); }
        });
        findViewById(R.id.rowNodes).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showNodePanel(); }
        });
        findViewById(R.id.rowBackup).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("导出设置", new Callable<String>() {
                    @Override public String call() { return Extras.exportSettings(MoreActivity.this); }
                });
            }
        });
        findViewById(R.id.rowRestore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("导入设置", "会从 netproxy-settings.json 读回规则、定时、AI 记忆与开关，继续吗？", new Runnable() {
                    @Override public void run() {
                        MoreActivity.this.run("导入设置", new Callable<String>() {
                            @Override public String call() { return Extras.importSettings(MoreActivity.this); }
                        });
                    }
                });
            }
        });
        txtDevMode = (TextView) findViewById(R.id.txtDevMode);
        rowEditNet = findViewById(R.id.rowEditNet);
        rowEditSing = findViewById(R.id.rowEditSing);
        rowDevRules = findViewById(R.id.rowDevRules);
        rowDevSchedules = findViewById(R.id.rowDevSchedules);
        rowDevDelays = findViewById(R.id.rowDevDelays);
        findViewById(R.id.rowDevMode).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleDevMode(); }
        });
        rowEditNet.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editConfig("net"); }
        });
        rowEditSing.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editConfig("sing"); }
        });
        rowDevRules.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editRules(); }
        });
        rowDevSchedules.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("清空定时任务", "会移除所有已设定的定时动作，继续吗？", new Runnable() {
                    @Override public void run() {
                        Extras.clearSchedules(MoreActivity.this);
                        showResult(I18n.t(MoreActivity.this, "定时任务已清空"));
                    }
                });
            }
        });
        rowDevDelays.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("清空延迟历史", "会清掉节点降温记录，继续吗？", new Runnable() {
                    @Override public void run() {
                        Extras.clearDelays(MoreActivity.this);
                        showResult(I18n.t(MoreActivity.this, "延迟历史已清空"));
                    }
                });
            }
        });
        refreshDevUi();
        addChevrons();
        refreshHints();
        I18n.localize(this);
    }

    private void addChevrons() {
        int[] ids = new int[] {
            R.id.rowRules, R.id.rowDirect, R.id.rowDelays, R.id.rowRollback,
            R.id.rowDiffNet, R.id.rowDiffSing, R.id.rowExport, R.id.rowImport,
            R.id.rowCache, R.id.rowVersion, R.id.rowUpdate, R.id.rowPerms, R.id.rowKernel,
            R.id.rowDevMode, R.id.rowEditNet, R.id.rowEditSing, R.id.rowDevRules,
            R.id.rowDevSchedules, R.id.rowDevDelays
        };
        for (int id : ids) {
            try {
                android.view.ViewGroup row = (android.view.ViewGroup) findViewById(id);
                if (row == null || row.getChildCount() == 0) continue;
                android.view.View first = row.getChildAt(0);
                if (first instanceof TextView) {
                    TextView t = (TextView) first;
                    t.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                    t.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_chevron, 0);
                    t.setCompoundDrawablePadding(dp(8));
                }
            } catch (Exception ignored) {}
        }
    }

    private void refreshDevUi() {
        boolean on = Extras.devMode(this);
        txtDevMode.setText(on ? I18n.t(this, "已开启 · 可改配置与规则") : I18n.t(this, "已关闭"));
        int vis = on ? View.VISIBLE : View.GONE;
        rowEditNet.setVisibility(vis);
        rowEditSing.setVisibility(vis);
        rowDevRules.setVisibility(vis);
        rowDevSchedules.setVisibility(vis);
        rowDevDelays.setVisibility(vis);
    }

    private void toggleDevMode() {
        final boolean on = Extras.devMode(this);
        if (!on) {
            confirm("开启开发者模式", "开启后可手动修改 netproxy.json、sing-box 配置与条件规则，改前会备份 .bak 并重启 NetProxy；改错可能导致断网。确定开启吗？", new Runnable() {
                @Override public void run() {
                    Extras.setDevMode(MoreActivity.this, true);
                    refreshDevUi();
                    showResult(I18n.t(MoreActivity.this, "开发者模式已开启"));
                }
            });
        } else {
            Extras.setDevMode(this, false);
            refreshDevUi();
            showResult(I18n.t(this, "开发者模式已关闭"));
        }
    }

    private void editConfig(final String which) {
        if (!Extras.devMode(this)) { showResult(I18n.t(this, "先开启开发者模式")); return; }
        showResult(I18n.t(this, "读取配置…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final String content = "net".equals(which) ? Extras.readNet() : Extras.readSing();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (content == null || content.isEmpty()) { showResult(I18n.t(MoreActivity.this, "读不到配置")); return; }
                        final EditText et = FeiyuDialog.input(MoreActivity.this, content, "", true);
                        et.setTextSize(11);
                        et.setTypeface(android.graphics.Typeface.MONOSPACE);
                        et.setSingleLine(false);
                        et.setHorizontallyScrolling(true);
                        LinearLayout box = new LinearLayout(MoreActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.addView(et, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));
                        FeiyuDialog.withBody(MoreActivity.this,
                                "net".equals(which) ? "编辑 netproxy.json" : "编辑 sing-box 配置",
                                I18n.t(MoreActivity.this, "保存前会备份 .bak 并重启 NetProxy；改错会导致断网，请确认 JSON 合法。"),
                                box,
                                "保存", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) {
                                        final String text = et.getText().toString();
                                        MoreActivity.this.run("保存配置", new Callable<String>() {
                                            @Override public String call() { return Extras.writeConfig(which, text); }
                                        });
                                    }
                                }, null, null, "取消");
                    }
                });
            }
        });
    }


    private void showNodePanel() {
        showResult(I18n.t(this, "读取节点列表…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final NetProxyCore core = new NetProxyCore();
                final org.json.JSONArray nodes = core.autoNodes();
                final String cur = core.currentSelection();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        final LinearLayout box = new LinearLayout(MoreActivity.this);
                        box.setOrientation(LinearLayout.VERTICAL);
                        String[] sel = (cur == null ? "" : cur).split("\\|", -1);
                        final String curProxy = sel.length > 0 ? sel[0] : "";
                        final String curSpeed = sel.length > 2 ? sel[2] : "";
                        if (nodes.length() == 0) {
                            showResult(I18n.t(MoreActivity.this, "读不到节点列表（NetProxy 未运行或 API 不可用）"));
                            return;
                        }
                        final android.app.Dialog dlg = FeiyuDialog.withBody(MoreActivity.this, "节点面板",
                                I18n.t(MoreActivity.this, "当前 Speed=") + (curSpeed.isEmpty() ? "—" : curSpeed)
                                        + "   Proxy=" + (curProxy.isEmpty() ? "—" : curProxy),
                                box,
                                "刷新", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) { showNodePanel(); }
                                }, null, null, "关闭");
                        for (int i = 0; i < nodes.length(); i++) {
                            final org.json.JSONObject n = nodes.optJSONObject(i);
                            if (n == null) continue;
                            final String tag = n.optString("tag", "");
                            int delay = n.optInt("delay", 0);
                            TextView row = new TextView(MoreActivity.this);
                            row.setText((tag.equals(curSpeed) ? "● " : "  ") + tag + "   " + (delay > 0 ? delay + "ms" : "—"));
                            row.setTextColor(android.graphics.Color.parseColor(tag.equals(curSpeed) ? "#76EEFF" : "#F3F8FD"));
                            row.setTextSize(13);
                            row.setBackgroundResource(R.drawable.bg_row);
                            row.setPadding(dp(12), dp(10), dp(12), dp(10));
                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            lp.topMargin = dp(6);
                            row.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    dlg.dismiss();
                                    final NetProxyCore c = new NetProxyCore();
                                    LinearLayout opts = new LinearLayout(MoreActivity.this);
                                    opts.setOrientation(LinearLayout.VERTICAL);
                                    TextView t1 = new TextView(MoreActivity.this);
                                    t1.setText(I18n.t(MoreActivity.this, "设为 Speed 节点"));
                                    t1.setTextColor(android.graphics.Color.parseColor("#76EEFF"));
                                    t1.setTextSize(14);
                                    t1.setBackgroundResource(R.drawable.bg_row);
                                    t1.setPadding(dp(12), dp(12), dp(12), dp(12));
                                    TextView t2 = new TextView(MoreActivity.this);
                                    t2.setText(I18n.t(MoreActivity.this, "设为 Proxy 节点"));
                                    t2.setTextColor(android.graphics.Color.parseColor("#F3F8FD"));
                                    t2.setTextSize(14);
                                    t2.setBackgroundResource(R.drawable.bg_row);
                                    t2.setPadding(dp(12), dp(12), dp(12), dp(12));
                                    opts.addView(t1);
                                    opts.addView(t2);
                                    final android.app.Dialog choose = FeiyuDialog.withBody(MoreActivity.this, tag, null, opts,
                                            "取消", new DialogInterface.OnClickListener() {
                                                @Override public void onClick(DialogInterface d2, int w2) { }
                                            }, null, null, null);
                                    t1.setOnClickListener(new View.OnClickListener() {
                                        @Override public void onClick(View v2) {
                                            choose.dismiss();
                                            MoreActivity.this.run("切换 Speed", new Callable<String>() {
                                                @Override public String call() {
                                                    try { return c.setSpeedNode(tag); }
                                                    catch (Exception e) { return "切换失败：" + e.getMessage(); }
                                                }
                                            });
                                        }
                                    });
                                    t2.setOnClickListener(new View.OnClickListener() {
                                        @Override public void onClick(View v2) {
                                            choose.dismiss();
                                            MoreActivity.this.run("切换 Proxy", new Callable<String>() {
                                                @Override public String call() {
                                                    try { return c.setProxyNode(tag); }
                                                    catch (Exception e) { return "切换失败：" + e.getMessage(); }
                                                }
                                            });
                                        }
                                    });
                                }
                            });
                            box.addView(row, lp);
                        }
                    }
                });
            }
        });
    }

    private void showKernelDialog() {
        final TextView body = new TextView(this);
        body.setText(I18n.t(this, "正在检查内核版本…"));
        body.setTextColor(android.graphics.Color.parseColor("#F3F8FD"));
        body.setTextSize(13);
        body.setLineSpacing(dp(3), 1f);
        body.setPadding(0, dp(6), 0, 0);
        final android.app.Dialog dlg = FeiyuDialog.withBody(this, "内核版本", null, body,
                "重新检查", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { showKernelDialog(); }
                }, null, null, "关闭");
        exec.execute(new Runnable() {
            @Override public void run() {
                final String report = Extras.checkKernelUpdate(MoreActivity.this, false);
                final String cur = Extras.kernelCurrent(MoreActivity.this);
                final String latest = Extras.kernelLatestTag(MoreActivity.this);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        StringBuilder sb = new StringBuilder();
                        sb.append(I18n.t(MoreActivity.this, "当前内核：")).append(cur.isEmpty() ? I18n.t(MoreActivity.this, "未知") : cur).append("\n");
                        sb.append(I18n.t(MoreActivity.this, "最新版本：")).append(latest.isEmpty() ? I18n.t(MoreActivity.this, "未知") : latest).append("\n");
                        sb.append(I18n.tr(MoreActivity.this, report));
                        body.setText(sb.toString());
                        refreshHints();
                    }
                });
            }
        });
    }

    private void showPermsDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(2);
        box.setPadding(0, pad, 0, 0);
        TextView body = new TextView(this);
        body.setText(I18n.tr(this, Perms.status(this)));
        body.setTextColor(android.graphics.Color.parseColor("#F3F8FD"));
        body.setTextSize(13);
        body.setLineSpacing(dp(3), 1f);
        box.addView(body);

        final boolean notifOk = Perms.notifGranted(this);
        TextView row1 = new TextView(this);
        row1.setText(notifOk ? I18n.t(this, "通知权限已授权") : I18n.t(this, "请求通知权限"));
        row1.setTextColor(android.graphics.Color.parseColor(notifOk ? "#8BA1B7" : "#76EEFF"));
        row1.setTextSize(13);
        row1.setBackgroundResource(R.drawable.bg_row);
        row1.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.topMargin = dp(10);
        if (!notifOk) {
            row1.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Perms.requestNotif(MoreActivity.this); }
            });
        }
        box.addView(row1, lp1);

        final boolean rootOk = Perms.rootGranted();
        TextView row2 = new TextView(this);
        row2.setText(rootOk ? I18n.t(this, "root 已授权") : I18n.t(this, "请求 root 授权"));
        row2.setTextColor(android.graphics.Color.parseColor(rootOk ? "#8BA1B7" : "#76EEFF"));
        row2.setTextSize(13);
        row2.setBackgroundResource(R.drawable.bg_row);
        row2.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = dp(8);
        if (!rootOk) {
            row2.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showResult(I18n.t(MoreActivity.this, "正在请求 root…"));
                    exec.execute(new Runnable() {
                        @Override public void run() {
                            final boolean ok = Perms.rootGranted();
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    showResult(I18n.t(MoreActivity.this, ok ? "root 已授权" : "root 未授权"));
                                }
                            });
                        }
                    });
                }
            });
        }
        box.addView(row2, lp2);

        FeiyuDialog.infoWithBody(this, "权限管理", box);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Perms.REQ_NOTIF) {
            showResult(I18n.t(this, Perms.notifGranted(this) ? "通知权限已授权" : "通知权限未授权"));
        }
    }

    private void refreshHints() {
        try {
            boolean en = I18n.isEnglish(this);
            String at = Extras.cachedAt(this);
            cacheHint.setText(at.isEmpty()
                    ? (en ? "No cache yet (recorded after a successful status refresh)" : "暂无缓存（状态刷新成功后自动记录）")
                    : (en ? "Last " + at + ": " + Extras.cachedState(this) : "上次 " + at + "：" + Extras.cachedState(this)));
            String sv = Extras.scriptVersion(this);
            String sn = Extras.scriptNotice(this);
            versionHint.setText(sn.isEmpty()
                    ? (en ? "Script v" + (sv.isEmpty() ? "unknown" : sv) : "后台脚本 v" + (sv.isEmpty() ? "未知" : sv))
                    : I18n.tr(this, sn));
            versionHint.setTextColor(android.graphics.Color.parseColor(sn.isEmpty() ? "#8BA1B7" : "#FFC66D"));
            android.widget.TextView kh = findViewById(R.id.txtKernelHint);
            if (kh != null) {
                String kn = Extras.kernelNotice(this);
                kh.setText(kn.isEmpty()
                        ? I18n.t(this, "检查 NetProxy 内核是否有新版本")
                        : I18n.tr(this, kn));
                kh.setTextColor(android.graphics.Color.parseColor(kn.isEmpty() ? "#8BA1B7" : "#FFC66D"));
            }
            String repo = Extras.p(this).getString("updateRepo", "");
            updateHint.setText(repo.isEmpty()
                    ? (en ? "Check the latest version on GitHub Releases (tap to set repo)" : "从 GitHub Releases 取最新版本号（点击填仓库）")
                    : (en ? "Repo " + repo : "仓库 " + repo));
        } catch (Exception ignored) {}
    }

    private void showInfo(final String title, final String msg) {
        FeiyuDialog.info(this, I18n.tr(this, title), I18n.tr(this, msg));
    }

    private void confirm(String title, String message, final Runnable onOk) {
        FeiyuDialog.confirm(this, title, message, "确认", onOk);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showResult(String text) {
        result.setVisibility(View.VISIBLE);
        result.setText(text);
        I18n.localize(this);
    }

    private void run(final String label, final Callable<String> task) {
        showResult(label + "…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String r;
                try { r = task.call(); }
                catch (Exception e) { r = "失败：" + e.getMessage(); }
                final String out = I18n.tr(MoreActivity.this, r);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        showResult(out);
                        refreshHints();
                        I18n.localize(MoreActivity.this);
                    }
                });
            }
        });
    }

    private EditText styledInput(String text, String hint) {
        EditText et = new EditText(this);
        et.setTextColor(Color.parseColor("#F3F8FD"));
        et.setHintTextColor(Color.parseColor("#8BA1B7"));
        et.setTextSize(13);
        et.setBackgroundResource(R.drawable.bg_input);
        int pad = dp(12);
        et.setPadding(pad, pad, pad, pad);
        et.setText(text == null ? "" : text);
        if (hint != null) et.setHint(hint);
        return et;
    }

    private void editRules() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView hint = new TextView(this);
        hint.setText(I18n.t(MoreActivity.this, "enabled=1 开启；动作 proxy_on / proxy_off / game_on / game_off / 留空"));
        hint.setTextColor(Color.parseColor("#8BA1B7"));
        hint.setTextSize(12);
        box.addView(hint);
        final EditText et = styledInput(Extras.rulesText(this), "enabled=1\nwifi=proxy_on\ncell=none");
        et.setSingleLine(false);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMinLines(4);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        FeiyuDialog.withBody(this, "条件自动切换规则", null, box,
                "保存并启用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString();
                        run("保存规则", new Callable<String>() {
                            @Override public String call() { Extras.saveRules(MoreActivity.this, text.replace("enabled=0", "enabled=1")); return "规则已保存并启用；守护每 30 秒检查一次"; }
                        });
                    }
                },
                "保存并停用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString().replace("enabled=1", "enabled=0");
                        run("保存规则", new Callable<String>() {
                            @Override public String call() { Extras.saveRules(MoreActivity.this, text); return "规则已保存并停用"; }
                        });
                    }
                }, "取消");
    }

    private void editDirectApp() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView hint = new TextView(this);
        String cur = Extras.directApps(this);
        hint.setText("当前直连：" + (cur.isEmpty() || "[]".equals(cur) ? "（无）" : cur) + "\n改动会先备份 .bak 再重启 NetProxy");
        hint.setTextColor(Color.parseColor("#8BA1B7"));
        hint.setTextSize(12);
        box.addView(hint);
        final EditText et = styledInput("", "包名，如 com.example.app");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        FeiyuDialog.withBody(this, "分应用直连", null, box,
                "加入直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { showResult("先填包名"); return; }
                        run("分应用直连", new Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(MoreActivity.this, new String[] { pkg }, true); }
                        });
                    }
                },
                "移出直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { showResult("先填包名"); return; }
                        run("分应用直连", new Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(MoreActivity.this, new String[] { pkg }, false); }
                        });
                    }
                }, "取消");
    }

    private void checkUpdateDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView hint = new TextView(this);
        hint.setText(I18n.t(MoreActivity.this, "填 GitHub 仓库 owner/repo，从 Releases 取最新版本号"));
        hint.setTextColor(Color.parseColor("#8BA1B7"));
        hint.setTextSize(12);
        box.addView(hint);
        final EditText et = styledInput(Extras.p(this).getString("updateRepo", ""), "owner/repo");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        FeiyuDialog.withBody(this, "检查更新", null, box,
                "保存并检查", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String repo = et.getText().toString().trim();
                        Extras.p(MoreActivity.this).edit().putString("updateRepo", repo).commit();
                        run("检查更新", new Callable<String>() {
                            @Override public String call() { return Extras.checkUpdate(MoreActivity.this); }
                        });
                    }
                }, null, null, "取消");
    }
}
