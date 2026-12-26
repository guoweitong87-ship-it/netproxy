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
    private TextView cacheHint, versionHint, updateHint, exportHint;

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
        refreshHints();
        I18n.localize(this);
    }

    private void refreshHints() {
        try {
            String at = Extras.cachedAt(this);
            cacheHint.setText(at.isEmpty() ? "暂无缓存（状态刷新成功后自动记录）" : "上次 " + at + "：" + Extras.cachedState(this));
            String sv = Extras.scriptVersion(this);
            versionHint.setText("后台脚本 v" + (sv.isEmpty() ? "未知" : sv));
            String repo = Extras.p(this).getString("updateRepo", "");
            updateHint.setText(repo.isEmpty() ? "从 GitHub Releases 取最新版本号（点击填仓库）" : "仓库 " + repo);
        } catch (Exception ignored) {}
    }

    private void showInfo(final String title, final String msg) {
        try {
            ScrollView sv = new ScrollView(this);
            TextView tv = new TextView(this);
            tv.setText(msg);
            tv.setTextColor(Color.parseColor("#F3F8FD"));
            tv.setTextSize(13);
            int pad = dp(18);
            tv.setPadding(pad, dp(14), pad, dp(6));
            sv.addView(tv);
            new AlertDialog.Builder(this).setTitle(title).setView(sv)
                    .setPositiveButton("好", null).show();
        } catch (Exception e) {
            showResult(title + "：" + msg);
        }
    }

    private void confirm(String title, String message, final Runnable onOk) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setPositiveButton("确认", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { onOk.run(); }
                })
                .setNegativeButton("取消", null).show();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showResult(String text) {
        result.setVisibility(View.VISIBLE);
        result.setText(text);
    }

    private void run(final String label, final Callable<String> task) {
        showResult(label + "…");
        exec.execute(new Runnable() {
            @Override public void run() {
                String r;
                try { r = task.call(); }
                catch (Exception e) { r = "失败：" + e.getMessage(); }
                final String out = r;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        showResult(out);
                        refreshHints();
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
        hint.setText("enabled=1 开启；动作 proxy_on / proxy_off / game_on / game_off / 留空");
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
        new AlertDialog.Builder(this).setTitle("条件自动切换规则").setView(box)
                .setPositiveButton("保存并启用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString();
                        run("保存规则", new Callable<String>() {
                            @Override public String call() { Extras.saveRules(MoreActivity.this, text.replace("enabled=0", "enabled=1")); return "规则已保存并启用；守护每 30 秒检查一次"; }
                        });
                    }
                })
                .setNeutralButton("保存并停用", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String text = et.getText().toString().replace("enabled=1", "enabled=0");
                        run("保存规则", new Callable<String>() {
                            @Override public String call() { Extras.saveRules(MoreActivity.this, text); return "规则已保存并停用"; }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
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
        new AlertDialog.Builder(this).setTitle("分应用直连").setView(box)
                .setPositiveButton("加入直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { showResult("先填包名"); return; }
                        run("分应用直连", new Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(MoreActivity.this, new String[] { pkg }, true); }
                        });
                    }
                })
                .setNeutralButton("移出直连", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String pkg = et.getText().toString().trim();
                        if (pkg.isEmpty()) { showResult("先填包名"); return; }
                        run("分应用直连", new Callable<String>() {
                            @Override public String call() { return Extras.editDirectApps(MoreActivity.this, new String[] { pkg }, false); }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    private void checkUpdateDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(6), pad, dp(4));
        TextView hint = new TextView(this);
        hint.setText("填 GitHub 仓库 owner/repo，从 Releases 取最新版本号");
        hint.setTextColor(Color.parseColor("#8BA1B7"));
        hint.setTextSize(12);
        box.addView(hint);
        final EditText et = styledInput(Extras.p(this).getString("updateRepo", ""), "owner/repo");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        box.addView(et, lp);
        new AlertDialog.Builder(this).setTitle("检查更新").setView(box)
                .setPositiveButton("保存并检查", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String repo = et.getText().toString().trim();
                        Extras.p(MoreActivity.this).edit().putString("updateRepo", repo).commit();
                        run("检查更新", new Callable<String>() {
                            @Override public String call() { return Extras.checkUpdate(MoreActivity.this); }
                        });
                    }
                })
                .setNegativeButton("取消", null).show();
    }
}
