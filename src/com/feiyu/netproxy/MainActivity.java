package com.feiyu.netproxy;

import android.app.Activity;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Map<String, String> pretty = new HashMap<String, String>() {{
        put("com.roblox.client", "Roblox");
        put("com.gaijingames.wtm", "War Thunder Mobile");
    }};

    private TextView pillStatus, txtUpdated, txtService, txtExit, txtDaemon, txtPaused,
            txtForeground, txtGameState, txtGameCount, txtOutput, txtMood, txtCredit, txtGameHint, txtRoot, txtLang;
    private Switch switchLog;
    private ImageView whaleGirl;
    private Switch switchGame, switchAutoDetect, switchAutoNode;
    private EditText editPkg;
    private LinearLayout listGames;
    private File packDir;
    private List<String> games = new ArrayList<>();
    private boolean updatingSwitch = false;
    private boolean refreshing = false;
    private boolean pendingRefresh = false;
    private boolean rootPromptShown = false;
    private long lastGuardNotify = 0;
    private long lastAutoStart = 0;
    private String lastDaemon = "";
    private NetProxyCore core;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTick = new Runnable() {
        @Override public void run() {
            refreshStatus();
            refreshHandler.postDelayed(this, 8000);
        }
    };

    private static final String STATUS_CMD =
            "echo \"game=$(cat /data/adb/game-mode-status 2>/dev/null)\"; " +
            "sh /data/adb/game-auto.sh lite 2>&1; echo; " +
            "echo '--- 游戏列表 ---'; cat /data/adb/game-mode-games.txt 2>/dev/null";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        packDir = new File(getFilesDir(), "pack");
        core = new NetProxyCore();
        setContentView(R.layout.activity_main);

        pillStatus = findViewById(R.id.pillStatus);
        txtUpdated = findViewById(R.id.txtUpdated);
        txtService = findViewById(R.id.txtService);
        txtExit = findViewById(R.id.txtExit);
        txtDaemon = findViewById(R.id.txtDaemon);
        txtPaused = findViewById(R.id.txtPaused);
        txtForeground = findViewById(R.id.txtForeground);
        txtGameState = findViewById(R.id.txtGameState);
        txtGameCount = findViewById(R.id.txtGameCount);
        txtOutput = findViewById(R.id.txtOutput);
        txtMood = findViewById(R.id.txtMood);
        txtCredit = findViewById(R.id.txtCredit);
        whaleGirl = findViewById(R.id.whaleGirl);
        switchGame = findViewById(R.id.switchGame);
        switchAutoDetect = findViewById(R.id.switchAutoDetect);
        switchAutoNode = findViewById(R.id.switchAutoNode);
        txtGameHint = findViewById(R.id.txtGameHint);
        txtRoot = findViewById(R.id.txtRoot);
        txtLang = findViewById(R.id.txtLang);
        switchLog = findViewById(R.id.switchLog);
        editPkg = findViewById(R.id.editPkg);
        listGames = findViewById(R.id.listGames);

        switchGame.setThumbTintList(ColorStateList.valueOf(col(R.color.accent)));
        switchGame.setTrackTintList(ColorStateList.valueOf(Color.parseColor("#263650")));
        switchAutoDetect.setThumbTintList(ColorStateList.valueOf(col(R.color.accent)));
        switchAutoDetect.setTrackTintList(ColorStateList.valueOf(Color.parseColor("#263650")));
        switchAutoNode.setThumbTintList(ColorStateList.valueOf(col(R.color.accent)));
        switchAutoNode.setTrackTintList(ColorStateList.valueOf(Color.parseColor("#263650")));
        switchLog.setThumbTintList(ColorStateList.valueOf(col(R.color.accent)));
        switchLog.setTrackTintList(ColorStateList.valueOf(Color.parseColor("#263650")));
        switchAutoDetect.setChecked(Prefs.autoDetect(this));
        switchAutoNode.setChecked(Prefs.autoNode(this));
        switchLog.setChecked(Prefs.logging(this));

        switchGame.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                if (isChecked) switchGameMode(true);
                else switchGameMode(false);
            }
        });
        switchAutoDetect.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                setAutoOption(true, isChecked);
            }
        });
        switchAutoNode.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                setAutoOption(false, isChecked);
            }
        });
        switchLog.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                setLoggingOption(isChecked);
            }
        });

        findViewById(R.id.btnProxyOff).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("关闭代理", "关闭后所有流量直连，后台守护会暂停自动重启。确认关闭吗？", new Runnable() {
                    @Override public void run() { switchProxyEnabled(false); }
                });
            }
        });
        findViewById(R.id.btnProxyOn).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchProxyEnabled(true); }
        });
        findViewById(R.id.btnInstall).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("安装 / 更新后台组件", "会写入 /data/adb 并启动守护，需要 root 授权。继续吗？", new Runnable() {
                    @Override public void run() { installComponents(); }
                });
            }
        });
        findViewById(R.id.btnStart).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runAction("sh /data/adb/start-extras.sh 2>&1"); }
        });
        findViewById(R.id.btnRefresh).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshStatus(); }
        });
        findViewById(R.id.btnAdd).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { addGame(); }
        });
        findViewById(R.id.btnPick).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickApp(); }
        });
        findViewById(R.id.btnChat).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, ChatActivity.class)); }
        });
        findViewById(R.id.btnRoot).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestRootPermission(); }
        });
        findViewById(R.id.btnOptimal).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("一键最优配置", "会先备份并检查配置（auto_start、Auto block/伪节点、Play 分流、IPv6/DNS 报告），再清除代理暂停、Proxy 设为 Auto、Speed 设为实测最快节点、清除游戏锁定并拉起守护；不改 DNS/IPv6/分流规则，继续吗？", new Runnable() {
                    @Override public void run() { runOptimal(); }
                });
            }
        });
        findViewById(R.id.btnLogs).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, LogActivity.class)); }
        });
        txtLang.setText(I18n.isEnglish(this) ? "中文" : "EN");
        findViewById(R.id.txtLang).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showLanguageDialog(); }
        });
        findViewById(R.id.btnRepair).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("自修复", "会清除代理暂停、重启 NetProxy 并拉起守护，确认修复吗？", new Runnable() {
                    @Override public void run() { runSelfRepair(); }
                });
            }
        });
        findViewById(R.id.btnConfigRepair).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("配置修复", "会检查并修正 auto_start、Auto 组 block/伪节点，随后重启 NetProxy；不会重置 DNS、IPv6 或分流规则。继续吗？", new Runnable() {
                    @Override public void run() { runConfigRepair(); }
                });
            }
        });

        View.OnClickListener creditClick = new View.OnClickListener() {
            @Override public void onClick(View v) { showCredits(); }
        };
        findViewById(R.id.heroCard).setOnClickListener(creditClick);
        whaleGirl.setOnClickListener(creditClick);
        txtCredit.setOnClickListener(creditClick);
        ObjectAnimator pulse = ObjectAnimator.ofFloat(pillStatus, "alpha", 0.68f, 1f);
        pulse.setDuration(1700);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.start();
        View hero = findViewById(R.id.heroCard);
        hero.setAlpha(0f);
        hero.setTranslationY(dp(10));
        hero.animate().alpha(1f).translationY(0f).setDuration(600).start();
        ObjectAnimator floatAnim = ObjectAnimator.ofFloat(whaleGirl, "translationY", 0f, -dp(5), 0f);
        floatAnim.setDuration(2600);
        floatAnim.setStartDelay(300);
        floatAnim.setRepeatCount(ObjectAnimator.INFINITE);
        floatAnim.start();
        addMoreButton();
        checkRootOnStart();
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            txtCredit.setText("本地控制 · 不上传数据 · 鲸鱼娘署名 · v" + v);
        } catch (Exception ignored) {}
        I18n.localize(this);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshHandler.removeCallbacks(refreshTick);
        refreshStatus();
        refreshHandler.postDelayed(refreshTick, 8000);
    }

    @Override protected void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshTick);
    }

    // ================= 7.0 更多功能 =================
    private void addMoreButton() {
        try {
            if (!(txtCredit.getParent() instanceof LinearLayout)) return;
            LinearLayout root = (LinearLayout) txtCredit.getParent();
            Button b = new Button(this);
            b.setText("更多功能");
            b.setAllCaps(false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showMoreMenu(); }
            });
            int idx = root.indexOfChild(txtCredit);
            root.addView(b, Math.max(0, idx));
        } catch (Exception ignored) {}
    }

    private void showInfo(final String title, final String msg) {
        try {
            new AlertDialog.Builder(MainActivity.this).setTitle(title).setMessage(msg)
                    .setPositiveButton("好", null).show();
        } catch (Exception e) {
            txtOutput.setText(title + "：" + msg);
        }
    }

    private void bgTask(final String label, final java.util.concurrent.Callable<String> task) {
        txtOutput.setText(label + "…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String r;
                try { r = task.call(); }
                catch (Exception e) { r = "失败：" + e.getMessage(); }
                final String out = r;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(out);
                        showInfo(label, out);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void showMoreMenu() {
        String[] items = new String[] {
            "状态缓存", "节点延迟历史", "条件自动切换规则", "分应用直连",
            "游戏列表导出", "游戏列表导入", "一键回滚配置",
            "配置对比（netproxy.json）", "配置对比（sing-box config.json）",
            "检查更新", "脚本版本 / AI 记忆"
        };
        new AlertDialog.Builder(this).setTitle("更多功能").setItems(items, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int which) {
                switch (which) {
                    case 0: {
                        String at = Extras.cachedAt(MainActivity.this);
                        showInfo("状态缓存", at.isEmpty() ? "还没有缓存" : Extras.cachedState(MainActivity.this) + "\n记录于 " + at);
                        break;
                    }
                    case 1: showInfo("节点延迟历史", Extras.delayReport(MainActivity.this)); break;
                    case 2: editRules(); break;
                    case 3: editDirectApp(); break;
                    case 4: bgTask("导出游戏列表", new java.util.concurrent.Callable<String>() {
                        @Override public String call() { return Extras.exportGames(MainActivity.this); }
                    }); break;
                    case 5: bgTask("导入游戏列表", new java.util.concurrent.Callable<String>() {
                        @Override public String call() { return Extras.importGames(MainActivity.this); }
                    }); break;
                    case 6: {
                        confirm("一键回滚配置", "会用 .bak 覆盖当前的 netproxy.json 和 sing-box 配置并重启 NetProxy。确认吗？", new Runnable() {
                            @Override public void run() {
                                bgTask("一键回滚", new java.util.concurrent.Callable<String>() {
                                    @Override public String call() { return Extras.rollback(MainActivity.this); }
                                });
                            }
                        });
                        break;
                    }
                    case 7: showInfo("配置对比 · netproxy.json", Extras.diffConfig(MainActivity.this, "net")); break;
                    case 8: showInfo("配置对比 · sing-box", Extras.diffConfig(MainActivity.this, "sing")); break;
                    case 9: checkUpdateDialog(); break;
                    case 10: {
                        String ver = "";
                        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
                        String sv = Extras.scriptVersion(MainActivity.this);
                        String mem = Extras.aiMemory(MainActivity.this);
                        showInfo("脚本版本 / AI 记忆",
                                "App v" + ver + "\n后台脚本 v" + (sv.isEmpty() ? "未知（点安装/更新后台组件）" : sv)
                                + "\n\nAI 记忆：" + (mem.isEmpty() ? "（空）" : mem));
                        break;
                    }
                }
            }
        }).show();
    }

    private void editRules() {
        final EditText et = new EditText(this);
        et.setSingleLine(false);
        et.setText(Extras.rulesText(this));
        et.setHint("enabled=1\nwifi=proxy_on\ncell=none\nnight_start=23:00\nnight_end=07:00\nnight=proxy_off\nlowbatt=20\nlowbatt_action=proxy_off");
        new AlertDialog.Builder(this).setTitle("条件自动切换规则")
                .setMessage("enabled=0 关闭。动作：proxy_on / proxy_off / game_on / game_off / 留空")
                .setView(et)
                .setPositiveButton("保存并启用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString();
                        bgTask("保存规则", new java.util.concurrent.Callable<String>() {
                            @Override public String call() { Extras.saveRules(MainActivity.this, text); return "规则已保存，守护会每 30 秒检查一次"; }
                        });
                    }
                })
                .setNeutralButton("保存并停用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString().replace("enabled=1", "enabled=0");
                        bgTask("保存规则", new java.util.concurrent.Callable<String>() {
                            @Override public String call() { Extras.saveRules(MainActivity.this, text); return "规则已保存并停用"; }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    private void editDirectApp() {
        final EditText et = new EditText(this);
        et.setHint("包名，如 com.example.app");
        new AlertDialog.Builder(this).setTitle("分应用直连")
                .setMessage("输入包名加入直连规则，或从直连规则里移出；改动会备份 .bak 并重启 NetProxy。当前直连：" + Extras.directApps(this))
                .setView(et)
                .setPositiveButton("加入直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { toast("先填包名"); return; }
                        bgTask("分应用直连", new java.util.concurrent.Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(MainActivity.this, new String[] { pkg }, true); }
                        });
                    }
                })
                .setNeutralButton("移出直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { toast("先填包名"); return; }
                        bgTask("分应用直连", new java.util.concurrent.Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(MainActivity.this, new String[] { pkg }, false); }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    private void checkUpdateDialog() {
        final EditText et = new EditText(this);
        et.setHint("owner/repo，如 someone/FeiyuNetProxy");
        et.setText(Extras.p(this).getString("updateRepo", ""));
        new AlertDialog.Builder(this).setTitle("检查更新")
                .setMessage("填写 GitHub 仓库（owner/repo），从 releases 取最新版本号")
                .setView(et)
                .setPositiveButton("保存并检查", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String repo = et.getText().toString().trim();
                        Extras.p(MainActivity.this).edit().putString("updateRepo", repo).commit();
                        bgTask("检查更新", new java.util.concurrent.Callable<String>() {
                            @Override public String call() { return Extras.checkUpdate(MainActivity.this); }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    private void pickApp() {
        try {
            final PackageManager pm = getPackageManager();
            List<ApplicationInfo> all = pm.getInstalledApplications(PackageManager.GET_META_DATA);
            List<ApplicationInfo> candidates = new ArrayList<>();
            List<ApplicationInfo> gamesApps = new ArrayList<>();
            for (ApplicationInfo ai : all) {
                if (getPackageName().equals(ai.packageName)) continue;
                candidates.add(ai);
                boolean isGame = false;
                if (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME) isGame = true;
                if (isGame) gamesApps.add(ai);
            }
            final List<ApplicationInfo> show = gamesApps.isEmpty() ? candidates : gamesApps;
            Collections.sort(show, new Comparator<ApplicationInfo>() {
                @Override public int compare(ApplicationInfo a, ApplicationInfo b) {
                    return a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString());
                }
            });
            if (show.isEmpty()) { toast("没有可选应用"); return; }
            final String[] labels = new String[show.size()];
            for (int i = 0; i < show.size(); i++) {
                ApplicationInfo ai = show.get(i);
                labels[i] = ai.loadLabel(pm).toString() + "\n" + ai.packageName;
            }
            new AlertDialog.Builder(this)
                    .setTitle(gamesApps.isEmpty() ? "选择应用" : "选择游戏")
                    .setItems(labels, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            addGamePackage(show.get(which).packageName);
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Exception e) {
            toast("读取应用列表失败：" + e.getMessage());
        }
    }

    private void showCredits() {
        new AlertDialog.Builder(this)
                .setTitle("鲸鱼娘 · 溟月")
                .setMessage("社区二创形象，非 DeepSeek 官方。\n\n" +
                        "原型设计：上善无形 / 上善\n" +
                        "DeepSeek 拟人化二次设计：ZipZipPipe\n" +
                        "衍生制作与整理：bloodarea\n\n" +
                        "许可：CC BY-NC-SA 4.0（署名—非商业性使用—相同方式共享）\n" +
                        "图片：女仆鲸鱼娘立绘（萌娘百科 DeepSeek娘条目）\n" +
                        "图集：github.com/Iphsiibl/deepseek-whale-girl-gallery\n\n" +
                        "本应用非商业使用；如需商用请替换形象素材。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private int col(int id) {
        return getResources().getColor(id, getTheme());
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void setPill(TextView view, String text, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(34, Color.red(color), Color.green(color), Color.blue(color)));
        g.setStroke(dp(1), Color.argb(95, Color.red(color), Color.green(color), Color.blue(color)));
        g.setCornerRadius(dp(60));
        view.setBackground(g);
        view.setTextColor(color);
        view.setText(text);
    }

    private void confirm(String title, String message, final Runnable onOk) {
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("取消", null)
                .setPositiveButton("确认", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { onOk.run(); }
                })
                .show();
        I18n.localizeDialog(this, dlg);
    }

    private void showLanguageDialog() {
        final String[] names = new String[] { "简体中文", "English" };
        int checked = I18n.isEnglish(this) ? 1 : 0;
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("语言 / Language")
                .setSingleChoiceItems(names, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        I18n.setLanguage(MainActivity.this, which == 0 ? "zh" : "en");
                        dialog.dismiss();
                        recreate();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        I18n.localizeDialog(this, dlg);
    }

    private void refreshStatus() {
        if (refreshing) { pendingRefresh = true; return; }
        refreshing = true;
        txtUpdated.setText("正在读取状态…");
        exec.execute(new Runnable() {
            @Override public void run() {
                final String out = execRoot(STATUS_CMD);
                final NetProxyCore.State nativeState = core.readState();
                try { Extras.recordDelays(MainActivity.this, core.delays()); } catch (Exception ignored) {}
                try { Extras.runDueSchedules(MainActivity.this); } catch (Exception ignored) {}
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        refreshing = false;
                        parseStatus(out, nativeState);
                        if (pendingRefresh) { pendingRefresh = false; refreshStatus(); }
                    }
                });
            }
        });
    }

    private void parseStatus(String out, NetProxyCore.State nativeState) {
        String state = "", paused = "", daemon = "", proxy = "", auto = "", gameMode = "";
        List<String> fg = new ArrayList<>();
        List<String> nextGames = new ArrayList<>();
        boolean inGames = false;
        for (String raw : out.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("--- 游戏列表 ---")) { inGames = true; continue; }
            if (inGames) {
                if (!line.isEmpty()) nextGames.add(line);
                continue;
            }
            if (line.startsWith("game=")) gameMode = line.substring(5).trim();
            else if (line.startsWith("state=")) state = line.substring(6).trim();
            else if (line.startsWith("paused=")) paused = line.substring(7).trim();
            else if (line.startsWith("daemon=")) daemon = line.substring(7).trim();
            else if (line.startsWith("proxy=")) proxy = line.substring(6).trim();
            else if (line.startsWith("auto=")) auto = line.substring(5).trim();
            else if (line.startsWith("foreground=")) fg.add(line.substring(11).trim());
        }

        // 脚本版本（lite 输出 script=）
        for (String raw : out.split("\\r?\\n")) {
            String l = raw.trim();
            if (l.startsWith("script=")) Extras.setScriptVersion(this, l.substring(7).trim());
        }
        // 状态缓存：成功读到服务状态就存
        if (!state.isEmpty() || !proxy.isEmpty()) {
            Extras.saveState(this, "服务 " + (state.isEmpty() ? "未知" : state) + " · Proxy " + (proxy.isEmpty() ? "—" : proxy) + " · 守护 " + (daemon.isEmpty() ? "—" : daemon));
        }
        // 守护告警与临时 root 自动拉起
        lastDaemon = daemon;
        if (nativeState != null && nativeState.rootOk && "stopped".equals(daemon)) {
            long now = System.currentTimeMillis();
            if (lastAutoStart == 0 || now - lastAutoStart > 60000) {
                lastAutoStart = now;
                exec.execute(new Runnable() { @Override public void run() {
                    execRoot("if [ -f /data/adb/netproxy-guard.sh ]; then setsid sh /data/adb/netproxy-guard.sh >/dev/null 2>&1 & fi; if [ -f /data/adb/game-auto.sh ]; then setsid sh /data/adb/game-auto.sh daemon >/dev/null 2>&1 & fi");
                }});
            }
            if (now - lastGuardNotify > 600000) {
                lastGuardNotify = now;
                Extras.notifyGuard(this, "鲸鱼代理", "守护进程没在跑，已尝试自动拉起并提醒。");
            }
        }
        if (nativeState != null) {
            txtRoot.setText(nativeState.rootOk ? "已授权" : "未授权 / 不可用");
            txtRoot.setTextColor(nativeState.rootOk ? col(R.color.good) : col(R.color.warn));
            if (!nativeState.serviceState.isEmpty()) state = nativeState.serviceState;
            if (!nativeState.proxy.isEmpty()) proxy = nativeState.proxy;
            if (nativeState.rootOk) {
                paused = nativeState.paused ? "yes" : "no";
                auto = nativeState.gameAuto ? "on" : "off";
            }
        }

        boolean ready = "ready".equals(state);
        boolean isPaused = "yes".equals(paused);
        boolean starting = "preparing".equals(state) || "starting".equals(state);
        boolean stopping = "stopping".equals(state);
        boolean active = "on".equals(gameMode) && !isPaused;
        boolean usable = !isPaused && (ready || "running".equals(daemon) || !proxy.isEmpty());

        String pillText = "未就绪";
        int pillColor = col(R.color.warn);
        if (isPaused) { pillText = "已暂停"; pillColor = col(R.color.warn); }
        else if (ready) { pillText = "运行中"; pillColor = col(R.color.good); }
        else if ("stopped".equals(state)) { pillText = "已关闭"; pillColor = col(R.color.muted); }
        else if (starting) { pillText = "启动中"; pillColor = col(R.color.warn); }
        else if (stopping) { pillText = "停止中"; pillColor = col(R.color.warn); }
        else if ("failed".equals(state)) { pillText = "启动失败"; pillColor = col(R.color.danger); }
        else if (state.isEmpty()) { pillText = "未就绪"; pillColor = col(R.color.warn); }
        setPill(pillStatus, pillText, pillColor);

        String serviceText = "—";
        if (ready) serviceText = "运行中";
        else if ("stopped".equals(state)) serviceText = "已关闭";
        else if ("failed".equals(state)) serviceText = "启动失败";
        else if (starting) serviceText = "启动中";
        else if (stopping) serviceText = "停止中";
        else if (isPaused) serviceText = "已关闭";
        else serviceText = "状态未知";
        txtService.setText(serviceText);
        txtService.setTextColor(ready ? col(R.color.good) : (isPaused ? col(R.color.warn) : col(R.color.text)));

        String exit = "—";
        if (!proxy.isEmpty()) {
            if ("Auto".equals(proxy)) exit = "Auto（自动）";
            else exit = proxy.replace("Kitty Network/", "");
        }
        txtExit.setText(exit);

        txtDaemon.setText("running".equals(daemon) ? "运行中" : ("stopped".equals(daemon) ? "未运行" : "—"));
        txtDaemon.setTextColor("running".equals(daemon) ? col(R.color.good) : col(R.color.text));

        txtPaused.setText(isPaused ? "已手动暂停" : ("no".equals(paused) ? "正常" : "—"));
        txtPaused.setTextColor(isPaused ? col(R.color.warn) : col(R.color.text));

        if (fg.isEmpty()) txtForeground.setText("—");
        else if (fg.size() == 1 && "com.feiyu.netproxy".equals(fg.get(0))) txtForeground.setText("本应用");
        else txtForeground.setText(join(fg, " · "));

        txtGameState.setText(active ? "已开启 · 节点已固定" : (isPaused ? "代理已手动暂停" : "已关闭 · 跟随 Auto"));
        txtGameState.setTextColor(active ? col(R.color.accent) : col(R.color.muted));

        String mood;
        if (!"running".equals(daemon)) {
            mood = "守护还没起来，点「启动守护」叫我。";
        } else if (isPaused) {
            mood = "我先打个盹，想用时再叫醒我。";
        } else if (!ready && proxy.isEmpty()) {
            mood = "好像还没准备好，点刷新看看？";
        } else if (active) {
            mood = "游戏跑起来了，节点我盯着。";
        } else {
            mood = "网络交给我，你玩你的。";
        }
        txtMood.setText(mood);

        updatingSwitch = true;
        switchGame.setChecked(active);
        switchGame.setEnabled(usable);
        switchGame.setAlpha(usable ? 1f : 0.45f);
        if (nativeState != null && nativeState.rootOk) {
            if (!Prefs.has(this, "autoDetect")) Prefs.setAutoDetect(this, nativeState.autoDetect);
            if (!Prefs.has(this, "autoNode")) Prefs.setAutoNode(this, nativeState.autoNode);
            if (!Prefs.has(this, "logging")) Prefs.setLogging(this, nativeState.logging);
        }
        switchAutoDetect.setChecked(Prefs.autoDetect(this));
        switchAutoNode.setChecked(Prefs.autoNode(this));
        switchLog.setChecked(Prefs.logging(this));
        txtGameHint.setText(Prefs.autoDetect(this) ? "系统分类自动识别；已识别游戏无需配置" : "自动识别已关，只识别列表内游戏");
        updatingSwitch = false;

        games = nextGames;
        renderGames();
        txtUpdated.setText("最后更新 " + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()));
        I18n.localize(this);
    }

    private String join(List<String> items, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private void renderGames() {
        listGames.removeAllViews();
        txtGameCount.setText(games.size() + " 个");
        if (games.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("还没有游戏，在下方输入包名添加");
            empty.setTextColor(col(R.color.muted));
            empty.setTextSize(12);
            empty.setPadding(dp(4), dp(10), dp(4), dp(6));
            listGames.addView(empty);
            return;
        }
        for (final String pkg : games) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_row_pressed);
            int pad = dp(11);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, dp(6), 0, 0);
            row.setLayoutParams(rlp);

            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView name = new TextView(this);
            name.setText(pretty.containsKey(pkg) ? pretty.get(pkg) : pkg);
            name.setTextColor(col(R.color.text));
            name.setTextSize(14);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            names.addView(name);
            if (pretty.containsKey(pkg)) {
                TextView sub = new TextView(this);
                sub.setText(pkg);
                sub.setTextColor(col(R.color.muted));
                sub.setTextSize(10);
                sub.setPadding(0, dp(2), 0, 0);
                names.addView(sub);
            }
            row.addView(names);

            TextView remove = new TextView(this);
            remove.setText("移除");
            remove.setTextColor(col(R.color.danger));
            remove.setTextSize(12);
            remove.setPadding(dp(12), dp(6), dp(4), dp(6));
            remove.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    confirm("移除游戏", "从自动识别列表中移除 " + pkg + "？", new Runnable() {
                        @Override public void run() { removeGame(pkg); }
                    });
                }
            });
            row.addView(remove);
            listGames.addView(row);
        }
    }

    private void addGame() {
        String pkg = editPkg.getText().toString().trim();
        if (addGamePackage(pkg)) editPkg.setText("");
    }

    private boolean addGamePackage(String pkg) {
        if (pkg == null || pkg.isEmpty() || !pkg.matches("[A-Za-z0-9._]+")) {
            toast("包名格式不对");
            return false;
        }
        if (games.contains(pkg)) {
            toast("已经在列表里");
            return false;
        }
        String cmd = "f=/data/adb/game-mode-games.txt; touch \"$f\"; " +
                "if grep -qxF '" + pkg + "' \"$f\"; then echo '已存在'; " +
                "else echo '" + pkg + "' >> \"$f\"; echo '已添加'; fi";
        runAction(cmd);
        return true;
    }

    private void removeGame(final String pkg) {
        String cmd = "f=/data/adb/game-mode-games.txt; " +
                "if grep -qxF '" + pkg + "' \"$f\" 2>/dev/null; then " +
                "grep -vxF '" + pkg + "' \"$f\" > \"$f.tmp\" && mv \"$f.tmp\" \"$f\"; echo '已删除'; " +
                "else echo '未找到'; fi";
        runAction(cmd);
    }

    private void toast(String msg) {
        Toast.makeText(this, I18n.t(this, msg), Toast.LENGTH_SHORT).show();
    }

    private void checkRootOnStart() {
        exec.execute(new Runnable() {
            @Override public void run() {
                final boolean ok = isRootGranted(execRoot("id"));
                if (ok) {
                    if (Prefs.has(MainActivity.this, "autoDetect")) core.setAutoDetect(Prefs.autoDetect(MainActivity.this));
                    if (Prefs.has(MainActivity.this, "autoNode")) core.setAutoNode(Prefs.autoNode(MainActivity.this));
                    if (Prefs.has(MainActivity.this, "logging")) core.setLogging(Prefs.logging(MainActivity.this));
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        updateRootStatus(ok);
                        if (!ok && !rootPromptShown && !isFinishing()) {
                            rootPromptShown = true;
                            showRootDialog();
                        }
                    }
                });
            }
        });
    }

    private boolean isRootGranted(String out) {
        return RootShell.granted(out);
    }

    private void updateRootStatus(boolean ok) {
        if (txtRoot == null) return;
        txtRoot.setText(ok ? "已授权" : "未授权 / 不可用");
        txtRoot.setTextColor(ok ? col(R.color.good) : col(R.color.warn));
    }

    private void showRootDialog() {
        new AlertDialog.Builder(this)
                .setTitle("需要 root 权限")
                .setMessage("鲸鱼代理需要 root 权限来读取本机 NetProxy 配置、切换代理、管理游戏守护。\n\n点「请求授权」后，请在 root 管理器弹出的窗口中选「允许」。若用的是临时 root，请先取得临时 root。")
                .setPositiveButton("请求授权", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { requestRootPermission(); }
                })
                .setNegativeButton("稍后", null)
                .show();
    }

    private void requestRootPermission() {
        txtOutput.setText("正在请求 root 授权…");
        exec.execute(new Runnable() {
            @Override public void run() {
                final boolean ok = isRootGranted(execRoot("id"));
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        updateRootStatus(ok);
                        if (ok) {
                            Toast.makeText(MainActivity.this, "root 已授权", Toast.LENGTH_SHORT).show();
                            refreshStatus();
                        } else {
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("root 未授权")
                                    .setMessage("请在 root 管理器中允许本应用；临时 root 需要先取得权限。然后重试。")
                                    .setPositiveButton("重试", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface dialog, int which) { requestRootPermission(); }
                                    })
                                    .setNegativeButton("关闭", null)
                                    .show();
                        }
                    }
                });
            }
        });
    }

    private void setLoggingOption(final boolean on) {
        Prefs.setLogging(this, on);
        txtOutput.setText("执行中…");
        exec.execute(new Runnable() {
            @Override public void run() {
                final String msg = core.setLogging(on);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void setAutoOption(final boolean detect, final boolean on) {
        if (detect) Prefs.setAutoDetect(this, on); else Prefs.setAutoNode(this, on);
        txtOutput.setText("执行中…");
        exec.execute(new Runnable() {
            @Override public void run() {
                final String msg = detect ? core.setAutoDetect(on) : core.setAutoNode(on);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runOptimal() {
        txtOutput.setText("正在应用最优配置…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.fullOptimize(); }
                catch (Exception e) { out = "最优配置失败：" + e.getMessage(); }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runSelfRepair() {
        txtOutput.setText("正在自修复…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.selfRepair(); }
                catch (Exception e) { out = "自修复失败：" + e.getMessage(); }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runConfigRepair() {
        txtOutput.setText("正在配置修复…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.repairConfig(); }
                catch (Exception e) { out = "配置修复失败：" + e.getMessage(); }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void switchGameMode(final boolean on) {
        txtOutput.setText("执行中…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.setGameMode(on); }
                catch (Exception e) {
                    String fallback = execRoot("sh /data/adb/game-mode.sh " + (on ? "on" : "off") + " 2>&1");
                    out = fallback.isEmpty() ? "操作失败：" + e.getMessage() : fallback;
                }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void switchProxyEnabled(final boolean on) {
        txtOutput.setText("执行中…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.setProxyEnabled(on); }
                catch (Exception e) {
                    String fallback = execRoot("sh /data/adb/proxy-switch.sh " + (on ? "on" : "off") + " 2>&1");
                    out = fallback.isEmpty() ? "操作失败：" + e.getMessage() : fallback;
                }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runAction(final String cmd) {
        txtOutput.setText("执行中…");
        exec.execute(new Runnable() {
            @Override public void run() {
                final String out = execRoot(cmd);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(out.isEmpty() ? "完成" : out);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void installComponents() {
        txtOutput.setText("正在复制组件…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String copyResult;
                try { copyAssets(); copyResult = "组件已复制"; }
                catch (Exception e) { copyResult = "复制失败：" + e.getMessage(); }
                final String copyOut = copyResult;
                runOnUiThread(new Runnable() { @Override public void run() { txtOutput.setText(copyOut); } });
                if (!"组件已复制".equals(copyOut)) return;

                String cmd = "cd '" + packDir.getAbsolutePath() + "' && " +
                        "sh install-netproxy-guard.sh && sh install-game-auto.sh";
                final String out = execRoot(cmd);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(out.isEmpty() ? "安装完成" : out);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void copyAssets() throws Exception {
        if (!packDir.exists() && !packDir.mkdirs()) throw new Exception("无法创建目录");
        AssetManager am = getAssets();
        String[] names = new String[] {
            "adbtool.jar", "toast.sh", "game-mode.sh", "game-auto.sh",
            "install-game-auto.sh", "proxy-switch.sh",
            "netproxy-guard.sh", "install-netproxy-guard.sh", "auto-rules.sh",
            "WHALE_GIRL_ATTRIBUTION.md", "WHALE_GIRL_LICENSE.md"
        };
        for (String name : names) {
            InputStream in = null;
            OutputStream out = null;
            try {
                in = am.open(name);
                File dst = new File(packDir, name);
                out = new FileOutputStream(dst);
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            } finally {
                if (in != null) try { in.close(); } catch (Exception ignored) {}
                if (out != null) try { out.close(); } catch (Exception ignored) {}
            }
        }
    }

    private String execRoot(String cmd) {
        Process p = null;
        try {
            String su = RootShell.suPath();
            p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
            final Process proc = p;
            final boolean[] finished = new boolean[] { false };
            final boolean[] timedOut = new boolean[] { false };
            Thread watchdog = new Thread(new Runnable() {
                @Override public void run() {
                    try { Thread.sleep(30000); } catch (InterruptedException e) { return; }
                    if (!finished[0]) { timedOut[0] = true; try { proc.destroy(); } catch (Exception ignored) {} }
                }
            });
            watchdog.setDaemon(true);
            watchdog.start();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            int code = p.waitFor();
            finished[0] = true;
            watchdog.interrupt();
            String text = sb.toString().trim();
            if (timedOut[0]) return (text.isEmpty() ? "" : text + "\n") + "[超时]";
            if (code != 0) return (text.isEmpty() ? "" : text + "\n") + "[exit " + code + "]";
            return text;
        } catch (Exception e) {
            return "root 执行失败：" + e.getMessage();
        } finally {
            if (p != null) try { p.destroy(); } catch (Exception ignored) {}
        }
    }
}
