package com.feiyu.netproxy;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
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

import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 7.x 更多功能页：自动切换 / 分应用直连 / 延迟历史 / 导入导出 / 回滚 / 对比 / 更新 / 缓存 / 版本。 */
final class MorePage {
    private final MainActivity host;
    private final android.view.View root;
    MorePage(MainActivity host, android.view.View root) { this.host = host; this.root = root; init(); }
    @SuppressWarnings("unchecked")
    private <T extends android.view.View> T findViewById(int id) { return (T) root.findViewById(id); }
    private void runOnUiThread(Runnable r) { host.runOnUiThread(r); }
    private void startActivity(Intent i) { host.startActivity(i); }
    private String getPackageName() { return host.getPackageName(); }
    private Object getSystemService(String name) { return host.getSystemService(name); }
    private android.content.SharedPreferences getSharedPreferences(String n, int m) { return host.getSharedPreferences(n, m); }
    private android.content.res.Resources getResources() { return host.getResources(); }
    private PackageManager getPackageManager() { return host.getPackageManager(); }
    private String getString(int id) { return host.getString(id); }
    private android.content.res.Resources.Theme getTheme() { return host.getTheme(); }
    private java.io.File getFilesDir() { return host.getFilesDir(); }
    private android.content.res.AssetManager getAssets() { return host.getAssets(); }
    private Intent getIntent() { return host.getIntent(); }
    private void requestPermissions(String[] p, int c) { host.requestPermissions(p, c); }
    private android.content.Context getApplicationContext() { return host.getApplicationContext(); }
    private void recreate() { host.recreate(); }
    private void finish() { host.goHome(); }

    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private TextView result;
    private View resultBar;
    private TextView cacheHint, versionHint, updateHint, exportHint, txtDevMode;
    private View rowEditNet, rowEditSing, rowDevRules, rowDevSchedules, rowDevDelays;

    private void init() {
        result = (TextView) findViewById(R.id.txtMoreResult);
        resultBar = findViewById(R.id.resultBar);
        View.OnClickListener expand = new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (result.getText() != null && result.getText().length() > 0) {
                    FeiyuDialog.info(host, "执行结果", result.getText().toString());
                }
            }
        };
        result.setOnClickListener(expand);
        findViewById(R.id.btnResultExpand).setOnClickListener(expand);
        findViewById(R.id.btnResultClose).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resultBar.setVisibility(View.GONE); }
        });
        cacheHint = (TextView) findViewById(R.id.txtCacheHint);
        versionHint = (TextView) findViewById(R.id.txtVersionHint);
        updateHint = (TextView) findViewById(R.id.txtUpdateHint);
        exportHint = (TextView) findViewById(R.id.txtExportHint);
        findViewById(R.id.rowRules).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editRules(); }
        });
        findViewById(R.id.rowDirect).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editDirectApp(); }
        });
        findViewById(R.id.rowDelays).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showInfo("节点延迟历史", Extras.delayReport(host)); }
        });
        findViewById(R.id.rowRollback).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("一键回滚配置", "会用 .bak 覆盖当前的 netproxy.json 和 sing-box 配置并重启 NetProxy。确认吗？", new Runnable() {
                    @Override public void run() {
                        MorePage.this.run("一键回滚", new Callable<String>() {
                            @Override public String call() { return Extras.rollback(host); }
                        });
                    }
                });
            }
        });
        findViewById(R.id.rowDiffNet).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showInfo("配置对比 · netproxy.json", Extras.diffConfig(host, "net")); }
        });
        findViewById(R.id.rowDiffSing).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showInfo("配置对比 · sing-box", Extras.diffConfig(host, "sing")); }
        });
        findViewById(R.id.rowExport).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("导出游戏列表", new Callable<String>() {
                    @Override public String call() { return Extras.exportGames(host); }
                });
            }
        });
        findViewById(R.id.rowImport).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("导入游戏列表", "会从 game-list.txt 读取包名并覆盖当前列表。继续吗？", new Runnable() {
                    @Override public void run() {
                        MorePage.this.run("导入游戏列表", new Callable<String>() {
                            @Override public String call() { return Extras.importGames(host); }
                        });
                    }
                });
            }
        });
        findViewById(R.id.rowCache).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String at = Extras.cachedAt(host);
                showInfo("状态缓存", at.isEmpty() ? "还没有缓存" : Extras.cachedState(host) + "\n记录于 " + at);
            }
        });
        findViewById(R.id.rowVersion).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String ver = "";
                try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
                String sv = Extras.scriptVersion(host);
                String mem = Extras.aiMemory(host);
                showInfo("AI 记忆",
                        "App v" + ver + "\n后台脚本 v" + (sv.isEmpty() ? "未知（点安装/更新后台组件）" : sv)
                                + "\n\nAI 记忆：" + (mem.isEmpty() ? "（空）" : mem));
            }
        });
        findViewById(R.id.rowChangelog).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showChangelog(); }
        });
        findViewById(R.id.rowUpdate).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkUpdateDialog(); }
        });
        findViewById(R.id.rowReleases).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkUpdateNow(true); }
        });
        findViewById(R.id.rowAbout).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAbout(); }
        });
        findViewById(R.id.rowKernel).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showKernelDialog(); }
        });
        findViewById(R.id.rowTheme).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showThemeDialog(); }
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
                    @Override public String call() { return Extras.exportSettings(host); }
                });
            }
        });
        findViewById(R.id.rowRestore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("导入设置", "会从 netproxy-settings.json 读回规则、定时、AI 记忆与开关，继续吗？", new Runnable() {
                    @Override public void run() {
                        MorePage.this.run("导入设置", new Callable<String>() {
                            @Override public String call() { return Extras.importSettings(host); }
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
                        Extras.clearSchedules(host);
                        showResult(I18n.t(host, "定时任务已清空"));
                    }
                });
            }
        });
        rowDevDelays.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("清空延迟历史", "会清掉节点降温记录，继续吗？", new Runnable() {
                    @Override public void run() {
                        Extras.clearDelays(host);
                        showResult(I18n.t(host, "延迟历史已清空"));
                    }
                });
            }
        });
        findViewById(R.id.rowCopilot).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String r = Brain.copilotReport(host);
                FeiyuDialog.withBody(host, "网络副驾", r, null, "采纳建议", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        run("采纳建议", new Callable<String>() {
                            @Override public String call() { return Brain.adoptCopilot(host, new NetProxyCore()); }
                        });
                    }
                }, "看体验评分", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { showInfo("体验评分与周报", Brain.scoreReport(host)); }
                }, "关闭");
            }
        });
        findViewById(R.id.rowScore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                FeiyuDialog.withBody(host, "体验评分与周报", Brain.scoreReport(host), null, "测一次", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        run("测一次", new Callable<String>() {
                            @Override public String call() { return Brain.probe(host, new NetProxyCore()); }
                        });
                    }
                }, null, null, "关闭");
            }
        });
        findViewById(R.id.rowEvents).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                FeiyuDialog.withBody(host, "事件自动化", Brain.eventsHint(), null, "编辑规则", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { editRules(); }
                }, null, null, "关闭");
            }
        });
        findViewById(R.id.rowDiagnose).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("网络诊断", new Callable<String>() {
                    @Override public String call() { return Brain.diagnose(host, new NetProxyCore()); }
                });
            }
        });
        findViewById(R.id.rowLan).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (LanServer.running()) {
                    final String url = LanServer.url();
                    FeiyuDialog.withBody(host, "局域网网页控制台", "已开启：\n" + url + "\n\n只在同一局域网下能访问，关闭应用后服务会停。",
                            null, "复制地址", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { copyText(url); }
                            }, "关闭服务", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    LanServer.stop();
                                    showResult(I18n.t(host, "局域网控制台已关闭"));
                                }
                            }, "返回");
                } else {
                    final String r = LanServer.start(host);
                    showInfo("局域网网页控制台", r + "\n\n在电脑浏览器打开这个地址就能看状态、开关代理；token 每次启动都会变。");
                }
            }
        });
        findViewById(R.id.rowShare).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                FeiyuDialog.withBody(host, "配置分享码", "导出：把规则、定时、AI 记忆、游戏列表打成带校验的短码，发给朋友即可导入。\n导入：粘贴对方发来的 FY1. 开头的码。",
                        null, "导出", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                final String code = Brain.exportCode(host);
                                if (code.startsWith("FY1.")) copyText(code);
                                showInfo("配置分享码", code + "\n\n" + (code.startsWith("FY1.") ? "已复制到剪贴板" : ""));
                            }
                        }, "导入", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                final EditText et = styledInput("", "粘贴 FY1. 开头的分享码");
                                LinearLayout box = new LinearLayout(host);
                                box.setOrientation(LinearLayout.VERTICAL);
                                int pad = dp(18);
                                box.setPadding(pad, dp(6), pad, dp(4));
                                box.addView(et);
                                FeiyuDialog.withBody(host, "导入分享码", null, box, "导入", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dd, int ww) {
                                        final String code = et.getText().toString().trim();
                                        run("导入分享码", new Callable<String>() {
                                            @Override public String call() { return Brain.importCode(host, code); }
                                        });
                                    }
                                }, null, null, "取消");
                            }
                        }, "关闭");
            }
        });
        findViewById(R.id.rowTx).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String list = Ops.txList();
                final EditText et = styledInput("", "快照 ID（如 20261227-183500）");
                LinearLayout box = new LinearLayout(host);
                box.setOrientation(LinearLayout.VERTICAL);
                int pad = dp(18);
                box.setPadding(pad, dp(6), pad, dp(4));
                TextView tv = new TextView(host);
                tv.setText(list);
                tv.setTextColor(ThemeManager.color(host, R.color.muted));
                tv.setTextSize(12);
                box.addView(tv);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(10);
                box.addView(et, lp);
                FeiyuDialog.withBody(host, "配置事务快照", "改前自动留档，可按 ID 还原并重启 NetProxy", box,
                        "还原", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                final String id = et.getText().toString().trim();
                                okRestore(id);
                            }
                        }, null, null, "关闭");
                String first = list.split("\n")[0].trim();
                if (!first.isEmpty() && !first.startsWith("还没有")) et.setText(first.split("\\s+")[0]);
            }
        });
        findViewById(R.id.rowDrill).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                FeiyuDialog.withBody(host, "网络消防演习", "体检式只读检查；真实注入会 kill 核心进程，等守护自愈（最多 55 秒），期间网络会断。",
                        null, "体检式", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                run("网络消防演习", new Callable<String>() {
                                    @Override public String call() { return Ops.drill(new NetProxyCore()); }
                                });
                            }
                        }, "真实注入", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                confirm("真实故障注入", "会立刻 kill 掉 NetProxy 核心，网络会断几十秒，等守护自动拉起。确认吗？", new Runnable() {
                                    @Override public void run() {
                                        MorePage.this.run("真实故障注入", new Callable<String>() {
                                            @Override public String call() { return Ops.drillLive(new NetProxyCore()); }
                                        });
                                    }
                                });
                            }
                        }, "关闭");
            }
        });
        findViewById(R.id.rowPrivacy).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("隐私泄漏体检", new Callable<String>() {
                    @Override public String call() { return Ops.privacyCheck(host); }
                });
            }
        });
        findViewById(R.id.rowVpn).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("VPN 通道检查", new Callable<String>() {
                    @Override public String call() { return Ops.vpnCheck(host); }
                });
            }
        });
        findViewById(R.id.rowProfile).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("节点画像", new Callable<String>() {
                    @Override public String call() { return Ops.nodeProfile(new NetProxyCore()); }
                });
            }
        });
        findViewById(R.id.rowConn).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                run("连接看板", new Callable<String>() {
                    @Override public String call() { return Ops.connections(new NetProxyCore()); }
                });
            }
        });
        findViewById(R.id.rowSync).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { syncDialog(); }
        });
        refreshDevUi();
        addChevrons();
        refreshHints();
        I18n.localize(host);

    }


    private void okRestore(final String id) {
        if (id == null || id.isEmpty()) { showResult(I18n.t(host, "先填快照 ID")); return; }
        confirm("还原配置快照", "会用快照 " + id + "覆盖当前配置并重启 NetProxy，继续吗？", new Runnable() {
            @Override public void run() {
                MorePage.this.run("还原快照", new Callable<String>() {
                    @Override public String call() { return Ops.txRestore(id); }
                });
            }
        });
    }

    private void syncDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        final EditText url = styledInput(Ops.p(host).getString("davUrl", ""), "https://dav.example.com/feiyu/settings.json");
        final EditText user = styledInput(Ops.p(host).getString("davUser", ""), "用户名（可空）");
        final EditText pass = styledInput(Ops.p(host).getString("davPass", ""), "密码 / 应用专用密码");
        pass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(url);
        box.addView(user);
        box.addView(pass);
        FeiyuDialog.withBody(host, "WebDAV 同步", "凭据只存本机；上传/下载的是规则、定时、AI 记忆、游戏列表。", box,
                "上传", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        saveDav(url, user, pass);
                        run("WebDAV 上传", new Callable<String>() {
                            @Override public String call() { return Ops.webdavUpload(host); }
                        });
                    }
                }, "下载", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        saveDav(url, user, pass);
                        run("WebDAV 下载", new Callable<String>() {
                            @Override public String call() { return Ops.webdavDownload(host); }
                        });
                    }
                }, "关闭");
    }

    private void saveDav(EditText url, EditText user, EditText pass) {
        Ops.p(host).edit().putString("davUrl", url.getText().toString().trim())
                .putString("davUser", user.getText().toString().trim())
                .putString("davPass", pass.getText().toString()).commit();
    }

    private void addChevrons() {
        int[] ids = new int[] {
            R.id.rowRules, R.id.rowDirect, R.id.rowDelays, R.id.rowRollback,
            R.id.rowDiffNet, R.id.rowDiffSing, R.id.rowExport, R.id.rowImport,
            R.id.rowCache, R.id.rowVersion, R.id.rowUpdate, R.id.rowPerms, R.id.rowKernel, R.id.rowTheme, R.id.rowChangelog, R.id.rowReleases, R.id.rowAbout,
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
        boolean on = Extras.devMode(host);
        txtDevMode.setText(on ? I18n.t(host, "已开启 · 可改配置与规则") : I18n.t(host, "已关闭"));
        int vis = on ? View.VISIBLE : View.GONE;
        rowEditNet.setVisibility(vis);
        rowEditSing.setVisibility(vis);
        rowDevRules.setVisibility(vis);
        rowDevSchedules.setVisibility(vis);
        rowDevDelays.setVisibility(vis);
    }

    private void toggleDevMode() {
        final boolean on = Extras.devMode(host);
        if (!on) {
            confirm("开启开发者模式", "开启后可手动修改 netproxy.json、sing-box 配置与条件规则，改前会备份 .bak 并重启 NetProxy；改错可能导致断网。确定开启吗？", new Runnable() {
                @Override public void run() {
                    Extras.setDevMode(host, true);
                    refreshDevUi();
                    showResult(I18n.t(host, "开发者模式已开启"));
                }
            });
        } else {
            Extras.setDevMode(host, false);
            refreshDevUi();
            showResult(I18n.t(host, "开发者模式已关闭"));
        }
    }

    private void editConfig(final String which) {
        if (!Extras.devMode(host)) { showResult(I18n.t(host, "先开启开发者模式")); return; }
        showResult(I18n.t(host, "读取配置…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final String content = "net".equals(which) ? Extras.readNet() : Extras.readSing();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (content == null || content.isEmpty()) { showResult(I18n.t(host, "读不到配置")); return; }
                        final EditText et = FeiyuDialog.input(host, content, "", true);
                        et.setTextSize(11);
                        et.setTypeface(android.graphics.Typeface.MONOSPACE);
                        et.setSingleLine(false);
                        et.setHorizontallyScrolling(true);
                        LinearLayout box = new LinearLayout(host);
                        box.setOrientation(LinearLayout.VERTICAL);
                        box.addView(et, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));
                        FeiyuDialog.withBody(host,
                                "net".equals(which) ? "编辑 netproxy.json" : "编辑 sing-box 配置",
                                I18n.t(host, "保存前会备份 .bak 并重启 NetProxy；改错会导致断网，请确认 JSON 合法。"),
                                box,
                                "保存", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) {
                                        final String text = et.getText().toString();
                                        MorePage.this.run("保存配置", new Callable<String>() {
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
        NodePanel.show(host, exec);
    }

    private void showKernelDialog() {
        final TextView body = new TextView(host);
        body.setText(I18n.t(host, "正在检查内核版本…"));
        body.setTextColor(ThemeManager.color(host, R.color.text));
        body.setTextSize(13);
        body.setLineSpacing(dp(3), 1f);
        body.setPadding(0, dp(6), 0, 0);
        final android.app.Dialog dlg = FeiyuDialog.withBody(host, "内核版本", null, body,
                "重新检查", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { showKernelDialog(); }
                }, "一键更新内核", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        FeiyuDialog.withBody(host, "一键更新内核",
                                "将下载最新 NetProxy 模块（含内核）并覆盖安装，装完需要重启手机。继续？",
                                null, "更新", new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface dd, int ww) {
                                        body.setText(I18n.t(host, "正在下载并安装最新 NetProxy 模块…"));
                                        exec.execute(new Runnable() {
                                            @Override public void run() {
                                                final String r = Extras.updateNetProxyModule(host);
                                                runOnUiThread(new Runnable() {
                                                    @Override public void run() {
                                                        body.setText(I18n.tr(host, r));
                                                        refreshHints();
                                                    }
                                                });
                                            }
                                        });
                                    }
                                }, null, null, "取消");
                    }
                }, "关闭");
        exec.execute(new Runnable() {
            @Override public void run() {
                final String report = Extras.checkKernelUpdate(host, false);
                final String cur = Extras.kernelCurrent(host);
                final String latest = Extras.kernelLatestTag(host);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        StringBuilder sb = new StringBuilder();
                        sb.append(I18n.t(host, "当前内核：")).append(cur.isEmpty() ? I18n.t(host, "未知") : cur).append("\n");
                        sb.append(I18n.t(host, "最新版本：")).append(latest.isEmpty() ? I18n.t(host, "未知") : latest).append("\n");
                        sb.append(I18n.tr(host, report));
                        body.setText(sb.toString());
                        refreshHints();
                    }
                });
            }
        });
    }

    private void showChangelog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(host);
        LinearLayout list = new LinearLayout(host);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        list.setPadding(0, 0, 0, dp(4));
        try {
            java.io.InputStream in = getAssets().open(I18n.isEnglish(host) ? "changelog_en.md" : "changelog.md");
            java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            String line;
            TextView head = null;
            while ((line = br.readLine()) != null) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("# ")) continue;
                if (t.startsWith("## ")) {
                    head = new TextView(host);
                    head.setText(t.substring(3).trim());
                    head.setTextColor(ThemeManager.accent(host));
                    head.setTextSize(13);
                    head.setPadding(0, dp(14), 0, dp(4));
                    list.addView(head);
                } else if (t.startsWith("- ") || t.startsWith("* ")) {
                    TextView v = new TextView(host);
                    v.setText("• " + t.substring(2).trim());
                    v.setTextColor(ThemeManager.color(host, R.color.text));
                    v.setTextSize(12);
                    v.setLineSpacing(dp(3), 1.12f);
                    v.setPadding(dp(6), 0, 0, dp(2));
                    list.addView(v);
                } else {
                    TextView v = new TextView(host);
                    v.setText(t);
                    v.setTextColor(ThemeManager.color(host, R.color.text));
                    v.setTextSize(12);
                    v.setLineSpacing(dp(3), 1.12f);
                    v.setPadding(0, dp(2), 0, dp(2));
                    list.addView(v);
                }
            }
            br.close();
        } catch (Exception e) {
            TextView v = new TextView(host);
            v.setText("读不到更新日志：" + e.getMessage());
            v.setTextColor(ThemeManager.color(host, R.color.muted));
            v.setTextSize(12);
            list.addView(v);
        }
        sv.addView(list);
        box.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(430)));
        TextView more = new TextView(host);
        more.setText(I18n.t(host, "在浏览器查看完整更新日志"));
        more.setTextColor(ThemeManager.accent(host));
        more.setTextSize(12);
        more.setPadding(0, dp(10), 0, 0);
        more.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openUrl("https://github.com/guoweitong87-ship-it/netproxy/blob/main/CHANGELOG.md");
            }
        });
        box.addView(more);
        FeiyuDialog.infoWithBody(host, "更新日志", box);
    }

    private void showThemeDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView modeLabel = new TextView(host);
        modeLabel.setText(I18n.t(host, "显示模式"));
        modeLabel.setTextSize(12);
        modeLabel.setTextColor(ThemeManager.color(host, R.color.muted));
        box.addView(modeLabel);
        String[] modeKeys = new String[] { "auto", "light", "dark" };
        String[] modeNames = new String[] { "跟随系统", "白天", "夜间" };
        String curMode = ThemeManager.mode(host);
        for (int i = 0; i < modeKeys.length; i++) {
            final String key = modeKeys[i];
            TextView row = themeRow((curMode.equals(key) ? "● " : "○ ") + I18n.t(host, modeNames[i]), curMode.equals(key));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManager.setMode(host, key);
                    host.recreate();
                }
            });
            box.addView(row);
        }
        TextView accentLabel = new TextView(host);
        accentLabel.setText(I18n.t(host, "主题色"));
        accentLabel.setTextSize(12);
        accentLabel.setTextColor(ThemeManager.color(host, R.color.muted));
        accentLabel.setPadding(0, dp(12), 0, 0);
        box.addView(accentLabel);
        String[] accKeys = new String[] { "cyan", "purple", "pink", "green", "amber" };
        String[] accNames = new String[] { "青", "紫", "粉", "绿", "橙" };
        String curAcc = ThemeManager.accentKey(host);
        for (int i = 0; i < accKeys.length; i++) {
            final String key = accKeys[i];
            final boolean sel = curAcc.equals(key);
            LinearLayout rowBox = new LinearLayout(host);
            rowBox.setOrientation(LinearLayout.HORIZONTAL);
            rowBox.setGravity(android.view.Gravity.CENTER_VERTICAL);
            rowBox.setBackgroundResource(R.drawable.bg_row);
            int pad = dp(12);
            rowBox.setPadding(pad, dp(11), pad, dp(11));
            TextView dot = new TextView(host);
            dot.setText("●");
            dot.setTextSize(18);
            dot.setTextColor(ThemeManager.accentPreset(host, key));
            rowBox.addView(dot);
            TextView tv = new TextView(host);
            tv.setText(I18n.t(host, accNames[i]) + (sel ? "  ✓" : ""));
            tv.setTextSize(14);
            tv.setTextColor(sel ? ThemeManager.accentPreset(host, key) : ThemeManager.color(host, R.color.text));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = dp(10);
            rowBox.addView(tv, tlp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(6);
            rowBox.setLayoutParams(lp);
            rowBox.setClickable(true);
            rowBox.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ThemeManager.setAccent(host, key);
                    host.recreate();
                }
            });
            box.addView(rowBox);
        }
        TextView charLabel = new TextView(host);
        charLabel.setText(I18n.t(host, "角色卡"));
        charLabel.setTextSize(12);
        charLabel.setTextColor(ThemeManager.color(host, R.color.muted));
        charLabel.setPadding(0, dp(14), 0, 0);
        box.addView(charLabel);
        String curChar = Characters.key(host);
        String autoKey = Characters.modelKey(new AiManager(host).getModel());
        for (int i = 0; i < Characters.KEYS.length; i++) {
            final String key = Characters.KEYS[i];
            boolean sel = key.equals(curChar);
            String label = I18n.t(host, Characters.NAMES[i]);
            if ("auto".equals(key)) label = label + "（" + I18n.t(host, Characters.NAMES[indexOfKey(autoKey)]) + "）";
            TextView row = themeRow((sel ? "● " : "○ ") + label, sel);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Characters.setKey(host, key);
                    host.recreate();
                }
            });
            box.addView(row);
        }
        FeiyuDialog.infoWithBody(host, "外观与主题", box);
    }


    private int indexOfKey(String key) {
        for (int i = 0; i < Characters.KEYS.length; i++) if (Characters.KEYS[i].equals(key)) return i;
        return 1;
    }

    private TextView themeRow(String text, boolean selected) {
        TextView row = new TextView(host);
        row.setText(text);
        row.setTextSize(14);
        row.setTextColor(selected ? ThemeManager.accent(host) : ThemeManager.color(host, R.color.text));
        row.setBackgroundResource(R.drawable.bg_row);
        row.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        row.setLayoutParams(lp);
        return row;
    }

    private void showPermsDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(2);
        box.setPadding(0, pad, 0, 0);
        TextView body = new TextView(host);
        body.setText(I18n.tr(host, Perms.status(host)));
        body.setTextColor(ThemeManager.color(host, R.color.text));
        body.setTextSize(13);
        body.setLineSpacing(dp(3), 1f);
        box.addView(body);

        final boolean notifOk = Perms.notifGranted(host);
        TextView row1 = new TextView(host);
        row1.setText(notifOk ? I18n.t(host, "通知权限已授权") : I18n.t(host, "请求通知权限"));
        row1.setTextColor(notifOk ? ThemeManager.color(host, R.color.muted) : ThemeManager.accent(host));
        row1.setTextSize(13);
        row1.setBackgroundResource(R.drawable.bg_row);
        row1.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.topMargin = dp(10);
        if (!notifOk) {
            row1.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Perms.requestNotif(host); }
            });
        }
        box.addView(row1, lp1);

        final boolean rootOk = Perms.rootGranted();
        TextView row2 = new TextView(host);
        row2.setText(rootOk ? I18n.t(host, "root 已授权") : I18n.t(host, "请求 root 授权"));
        row2.setTextColor(rootOk ? ThemeManager.color(host, R.color.muted) : ThemeManager.accent(host));
        row2.setTextSize(13);
        row2.setBackgroundResource(R.drawable.bg_row);
        row2.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = dp(8);
        if (!rootOk) {
            row2.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showResult(I18n.t(host, "正在请求 root…"));
                    exec.execute(new Runnable() {
                        @Override public void run() {
                            final boolean ok = Perms.rootGranted();
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    showResult(I18n.t(host, ok ? "root 已授权" : "root 未授权"));
                                }
                            });
                        }
                    });
                }
            });
        }
        box.addView(row2, lp2);

        FeiyuDialog.infoWithBody(host, "权限管理", box);
    }

    void onPermissionResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == Perms.REQ_NOTIF) {
            showResult(I18n.t(host, Perms.notifGranted(host) ? "通知权限已授权" : "通知权限未授权"));
        }
    }

    private void refreshHints() {
        try {
            boolean en = I18n.isEnglish(host);
            String at = Extras.cachedAt(host);
            cacheHint.setText(at.isEmpty()
                    ? (en ? "No cache yet (recorded after a successful status refresh)" : "暂无缓存（状态刷新成功后自动记录）")
                    : (en ? "Last " + at + ": " + Extras.cachedState(host) : "上次 " + at + "：" + Extras.cachedState(host)));
            String sv = Extras.scriptVersion(host);
            String sn = Extras.scriptNotice(host);
            versionHint.setText(sn.isEmpty()
                    ? I18n.t(host, "查看 AI 记住的偏好")
                    : I18n.tr(host, sn));
            versionHint.setTextColor(ThemeManager.color(host, sn.isEmpty() ? R.color.muted : R.color.warn));
            android.widget.TextView th = findViewById(R.id.txtThemeHint);
            if (th != null) {
                String md = ThemeManager.mode(host);
                String modeName = "auto".equals(md) ? I18n.t(host, "跟随系统") : ("light".equals(md) ? I18n.t(host, "白天") : I18n.t(host, "夜间"));
                String ak = ThemeManager.accentKey(host);
                String accentName = "purple".equals(ak) ? I18n.t(host, "紫") : ("pink".equals(ak) ? I18n.t(host, "粉") : ("green".equals(ak) ? I18n.t(host, "绿") : I18n.t(host, "青")));
                th.setText(modeName + " · " + accentName);
            }
            android.widget.TextView kh = findViewById(R.id.txtKernelHint);
            if (kh != null) {
                String kn = Extras.kernelNotice(host);
                kh.setText(kn.isEmpty()
                        ? I18n.t(host, "检查 NetProxy 内核是否有新版本")
                        : I18n.tr(host, kn));
                kh.setTextColor(ThemeManager.color(host, kn.isEmpty() ? R.color.muted : R.color.warn));
            }
            String repo = Extras.updateRepo(host);
            updateHint.setText(en ? "Repo " + repo : "仓库 " + repo);
        } catch (Exception ignored) {}
    }

    void openUpdateCheck() { checkUpdateDialog(); }

    private void showAbout() {
        String ver = "";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView title = new TextView(host);
        title.setText("鲸鱼代理 · FeiyuNetProxy");
        title.setTextColor(ThemeManager.color(host, R.color.text));
        title.setTextSize(15);
        box.addView(title);
        TextView sub = new TextView(host);
        sub.setText("v" + ver + " · " + I18n.t(host, "开源 · 非商用 · 与 DeepSeek / NetProxy 官方无关"));
        sub.setTextColor(ThemeManager.color(host, R.color.muted));
        sub.setTextSize(11);
        sub.setPadding(0, dp(4), 0, 0);
        box.addView(sub);
        String[][] links = new String[][] {
                {"GitHub 仓库", "https://github.com/guoweitong87-ship-it/netproxy"},
                {"Releases 发布页", Extras.RELEASES_URL},
                {"问题反馈", "https://github.com/guoweitong87-ship-it/netproxy/issues"},
                {"更新日志", "https://github.com/guoweitong87-ship-it/netproxy/blob/main/CHANGELOG.md"}
        };
        for (int i = 0; i < links.length; i++) {
            final String url = links[i][1];
            TextView row = new TextView(host);
            row.setText("↗ " + I18n.t(host, links[i][0]));
            row.setTextColor(ThemeManager.accent(host));
            row.setTextSize(13);
            row.setPadding(0, dp(12), 0, 0);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openUrl(url); }
            });
            box.addView(row);
        }
        TextView note = new TextView(host);
        note.setText(I18n.t(host, "代码 MIT License；图片 CC BY-NC-SA 4.0，版权归各作者。\n按现状提供、无任何担保；需要 Root，改动系统配置的风险自担。\n本应用禁止商用；一切要钱卖软件的都是骗子。"));
        note.setTextColor(ThemeManager.color(host, R.color.muted));
        note.setTextSize(11);
        note.setLineSpacing(dp(4), 1.1f);
        note.setPadding(0, dp(16), 0, 0);
        box.addView(note);
        FeiyuDialog.infoWithBody(host, "关于", box);
    }

    private void copyText(String t) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    host.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("FeiyuNetProxy", t));
        } catch (Exception ignored) {}
    }

    private void openUrl(String url) {
        try {
            android.content.Intent it = new android.content.Intent(
                    android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
            it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            host.startActivity(it);
        } catch (Exception e) {
            showInfo("打不开链接", String.valueOf(e.getMessage()));
        }
    }

    private void openReleases() {
        try {
            android.content.Intent it = new android.content.Intent(
                    android.content.Intent.ACTION_VIEW, android.net.Uri.parse(Extras.RELEASES_URL));
            it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            host.startActivity(it);
        } catch (Exception e) {
            showInfo("下载与源码", "打不开浏览器：" + e.getMessage());
        }
    }

    private void showInfo(final String title, final String msg) {
        FeiyuDialog.info(host, I18n.tr(host, title), I18n.tr(host, msg));
    }

    private void confirm(String title, String message, final Runnable onOk) {
        FeiyuDialog.confirm(host, title, message, "确认", onOk);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showResult(String text) {
        resultBar.setVisibility(View.VISIBLE);
        result.setVisibility(View.VISIBLE);
        result.setText(text);
        I18n.localize(host);
        Anim.resultIn(resultBar);
    }

    private void run(final String label, final Callable<String> task) {
        showResult(label + "…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String r;
                try { r = task.call(); }
                catch (Exception e) { r = "失败：" + e.getMessage(); }
                final String out = I18n.tr(host, r);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        showResult(out);
                        refreshHints();
                        I18n.localize(host);
                    }
                });
            }
        });
    }

    private EditText styledInput(String text, String hint) {
        EditText et = new EditText(host);
        et.setTextColor(ThemeManager.color(host, R.color.text));
        et.setHintTextColor(ThemeManager.color(host, R.color.muted));
        et.setTextSize(13);
        et.setBackgroundResource(R.drawable.bg_input);
        int pad = dp(12);
        et.setPadding(pad, pad, pad, pad);
        et.setText(text == null ? "" : text);
        if (hint != null) et.setHint(hint);
        return et;
    }

    private void editRules() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView hint = new TextView(host);
        hint.setText(I18n.t(host, "enabled=1 开启；动作 proxy_on / proxy_off / game_on / game_off / 留空"));
        hint.setTextColor(ThemeManager.color(host, R.color.muted));
        hint.setTextSize(12);
        box.addView(hint);
        final EditText et = styledInput(Extras.rulesText(host), "enabled=1\nwifi=proxy_on\ncell=none");
        et.setSingleLine(false);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMinLines(4);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        FeiyuDialog.withBody(host, "条件自动切换规则", null, box,
                "保存并启用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString();
                        run("保存规则", new Callable<String>() {
                            @Override public String call() { Extras.saveRules(host, text.replace("enabled=0", "enabled=1")); return "规则已保存并启用；守护每 30 秒检查一次"; }
                        });
                    }
                },
                "保存并停用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString().replace("enabled=1", "enabled=0");
                        run("保存规则", new Callable<String>() {
                            @Override public String call() { Extras.saveRules(host, text); return "规则已保存并停用"; }
                        });
                    }
                }, "取消");
    }

    private void editDirectApp() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView hint = new TextView(host);
        String cur = Extras.directApps(host);
        hint.setText("当前直连：" + (cur.isEmpty() || "[]".equals(cur) ? "（无）" : cur) + "\n改动会先备份 .bak 再重启 NetProxy");
        hint.setTextColor(ThemeManager.color(host, R.color.muted));
        hint.setTextSize(12);
        box.addView(hint);
        final EditText et = styledInput("", "包名，如 com.example.app");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        FeiyuDialog.withBody(host, "分应用直连", null, box,
                "加入直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { showResult("先填包名"); return; }
                        run("分应用直连", new Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(host, new String[] { pkg }, true); }
                        });
                    }
                },
                "移出直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { showResult("先填包名"); return; }
                        run("分应用直连", new Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(host, new String[] { pkg }, false); }
                        });
                    }
                }, "取消");
    }

    private void checkUpdateDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        String cur = "";
        try { cur = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        TextView curTv = new TextView(host);
        curTv.setText(I18n.t(host, "当前版本 ") + "v" + cur);
        curTv.setTextColor(ThemeManager.color(host, R.color.text));
        curTv.setTextSize(13);
        box.addView(curTv);
        TextView hint = new TextView(host);
        hint.setText(I18n.t(host, "从 GitHub Releases 检查新版本"));
        hint.setTextColor(ThemeManager.color(host, R.color.muted));
        hint.setTextSize(12);
        hint.setPadding(0, dp(8), 0, 0);
        box.addView(hint);
        final EditText et = styledInput(Extras.updateRepo(host), "owner/repo");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        TextView link = new TextView(host);
        link.setText(I18n.t(host, "在浏览器打开 Releases"));
        link.setTextColor(ThemeManager.accent(host));
        link.setTextSize(12);
        link.setPadding(0, dp(10), 0, 0);
        link.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openReleases(); }
        });
        box.addView(link);
        FeiyuDialog.withBody(host, "检查更新", null, box,
                "检查", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String repo = et.getText().toString().trim();
                        Extras.p(host).edit().putString("updateRepo", repo).commit();
                        d.dismiss();
                        checkUpdateNow(false);
                    }
                }, null, null, "取消");
    }

    private void checkUpdateNow() { checkUpdateNow(false); }

    private void checkUpdateNow(final boolean alwaysShow) {
        showResult(I18n.t(host, "正在检查更新…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                Extras.ReleaseInfo rel = null;
                String err = "";
                String cur = "";
                try {
                    cur = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                    rel = Extras.fetchLatestRelease(host);
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final Extras.ReleaseInfo frel = rel;
                final String ferr = err;
                final String fcur = cur;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (frel == null) {
                            showInfo("检查更新", "检查失败：" + ferr);
                            return;
                        }
                        if (!alwaysShow && Extras.compareVer(frel.tag, fcur) <= 0) {
                            showInfo("检查更新", I18n.t(host, "已是最新版本 v") + fcur);
                            return;
                        }
                        showUpdateDialog(fcur, frel);
                    }
                });
            }
        });
    }

    private void showUpdateDialog(String cur, final Extras.ReleaseInfo rel) {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        final boolean isNewer = Extras.compareVer(rel.tag, cur) > 0;
        TextView head = new TextView(host);
        if (isNewer) {
            head.setText(I18n.t(host, "发现新版本 ") + rel.tag + I18n.t(host, "（当前版本 v") + cur + "）");
        } else {
            head.setText(I18n.t(host, "当前版本 v") + cur + " · " + I18n.t(host, "最新 ") + rel.tag);
        }
        head.setTextColor(ThemeManager.accent(host));
        head.setTextSize(13);
        box.addView(head);
        ScrollView sv = new ScrollView(host);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(230));
        slp.topMargin = dp(10);
        TextView notes = new TextView(host);
        String body = rel.body == null ? "" : rel.body.trim();
        String local = Extras.localChangelogForTag(host, rel.tag);
        if (!local.isEmpty()) body = local;
        notes.setText(body.isEmpty() ? I18n.t(host, "（无更新说明）") : body);
        notes.setTextColor(ThemeManager.color(host, R.color.text));
        notes.setTextSize(12);
        notes.setLineSpacing(dp(4), 1.15f);
        sv.addView(notes);
        box.addView(sv, slp);
        boolean anyAsset = false;
        for (int i = 0; i < rel.assetNames.size(); i++) {
            String an = rel.assetNames.get(i);
            if (an == null) continue;
            String low = an.toLowerCase();
            if (!low.endsWith(".apk") && !low.endsWith(".zip")) continue;
            if (low.endsWith(".apk")) anyAsset = true;
            final String fname = an;
            final String furl = rel.assetUrls.get(i);
            long sz = i < rel.assetSizes.size() ? rel.assetSizes.get(i) : 0;
            TextView row = new TextView(host);
            String size = sz > 0 ? String.format(Locale.US, "%.1f MB", sz / 1048576.0) : "";
            row.setText("⬇ " + an + (size.isEmpty() ? "" : "  (" + size + ")"));
            row.setTextColor(ThemeManager.accent(host));
            row.setTextSize(13);
            row.setPadding(0, dp(12), 0, 0);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showResult(Extras.downloadReleaseAsset(host, fname, furl));
                }
            });
            box.addView(row);
        }
        if (!anyAsset && rel.tag != null && rel.tag.startsWith("v")) {
            String ver = rel.tag.substring(1);
            String[] names = new String[] {"FeiyuNetProxy-" + ver + ".apk", "FeiyuNetProxy-" + ver + "-oldkey.apk"};
            for (int i = 0; i < names.length; i++) {
                final String fname = names[i];
                final String furl = "https://github.com/" + Extras.updateRepo(host)
                        + "/releases/download/" + rel.tag + "/" + fname;
                TextView row = new TextView(host);
                row.setText("⬇ " + fname);
                row.setTextColor(ThemeManager.accent(host));
                row.setTextSize(13);
                row.setPadding(0, dp(12), 0, 0);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showResult(Extras.downloadReleaseAsset(host, fname, furl));
                    }
                });
                box.addView(row);
            }
        }
        TextView hint = new TextView(host);
        hint.setText(I18n.t(host, "点附件直接在应用内下载（APK 与源码）；若浏览器打开发布页要求登录 GitHub，请改用应用内下载或复制链接。旧签名用户请选 oldkey 包。"));
        hint.setTextColor(ThemeManager.color(host, R.color.muted));
        hint.setTextSize(11);
        hint.setPadding(0, dp(12), 0, 0);
        box.addView(hint);
        FeiyuDialog.withBody(host, I18n.t(host, isNewer ? "发现新版本" : "最新版本"), null, box,
                "复制链接", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        copyText(rel.url.isEmpty() ? Extras.RELEASES_URL : rel.url);
                        d.dismiss();
                        showInfo("下载与源码", I18n.t(host, "链接已复制，可粘贴到浏览器或发给电脑打开"));
                    }
                }, "打开发布页", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        d.dismiss();
                        openUrl(rel.url.isEmpty() ? Extras.RELEASES_URL : rel.url);
                    }
                }, "关闭");
    }

}
