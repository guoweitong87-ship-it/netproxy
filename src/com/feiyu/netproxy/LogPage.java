package com.feiyu.netproxy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** In-app log viewer: source tabs, search, error-only filter, copy/share/clear and live tail. */
final class LogPage {
    private final MainActivity host;
    private final android.view.View root;
    LogPage(MainActivity host, android.view.View root) { this.host = host; this.root = root; init(); }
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

    private static final String GAME_LOG = "/data/adb/game-auto.log";
    private static final String GUARD_LOG = "/data/adb/netproxy-guard.log";
    private static final String APP_LOG = "/data/adb/netproxy-app.log";

    private TextView logText, logMeta, logStatus;
    private ScrollView scroll;
    private EditText search;
    private CheckBox errorsOnly;
    private Switch logSwitch;
    private RadioGroup source;
    private NetProxyCore core;
    private String file = GAME_LOG;
    private String raw = "";
    private String current = "";
    private boolean settingSwitch = false;
    private boolean loggingOn = true;
    private boolean scrollToEnd = true;

    private void init() {

        core = new NetProxyCore();
        logText = (TextView) findViewById(R.id.logText);
        logText.setTag("noi18n");
        logMeta = (TextView) findViewById(R.id.logMeta);
        logStatus = (TextView) findViewById(R.id.logStatus);
        scroll = (ScrollView) findViewById(R.id.logScroll);
        search = (EditText) findViewById(R.id.logSearch);
        errorsOnly = (CheckBox) findViewById(R.id.checkErrors);
        logSwitch = (Switch) findViewById(R.id.logSwitch);
        source = (RadioGroup) findViewById(R.id.logSource);
        logSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(getResources().getColor(R.color.accent, getTheme())));
        logSwitch.setTrackTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#263650")));
        loggingOn = Prefs.logging(host);
        settingSwitch = true;
        logSwitch.setChecked(loggingOn);
        settingSwitch = false;

        findViewById(R.id.logBack).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        source.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup group, int checkedId) {
                file = checkedId == R.id.radioGuard ? GUARD_LOG : (checkedId == R.id.radioApp ? APP_LOG : GAME_LOG);
                scrollToEnd = true;
                refresh();
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilter(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        errorsOnly.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) { applyFilter(); }
        });
        logSwitch.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, final boolean isChecked) {
                if (settingSwitch) return;
                Prefs.setLogging(host, isChecked);
                new Thread(new Runnable() {
                    @Override public void run() {
                        core.setLogging(isChecked);
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                loggingOn = isChecked;
                                updateSwitchLabel();
                                Toast.makeText(host, isChecked ? "运行日志已打开" : "运行日志已关闭", Toast.LENGTH_SHORT).show();
                                refresh();
                            }
                        });
                    }
                }).start();
            }
        });
        findViewById(R.id.btnLogRefresh).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(); }
        });
        findViewById(R.id.btnLogCopy).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("运行日志", current.isEmpty() ? "暂无日志" : current));
                Toast.makeText(host, "已复制当前筛选结果", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btnLogShare).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (current.isEmpty()) { Toast.makeText(host, "没有可分享的日志", Toast.LENGTH_SHORT).show(); return; }
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_SUBJECT, "鲸鱼代理运行日志");
                i.putExtra(Intent.EXTRA_TEXT, current);
                startActivity(Intent.createChooser(i, "分享运行日志"));
            }
        });
        findViewById(R.id.btnLogAi).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (current.isEmpty()) { Toast.makeText(host, "没有可转发的日志", Toast.LENGTH_SHORT).show(); return; }
                host.openChatWithLog(current, GUARD_LOG.equals(file) ? "代理守护日志" : (APP_LOG.equals(file) ? "应用记录" : "游戏模式日志"));
            }
        });
        findViewById(R.id.btnLogRepair).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                FeiyuDialog.confirm(host, "一键自修复",
                        "会清除代理暂停标志、重启 NetProxy 并拉起守护，继续吗？", "修复", new Runnable() {
                            @Override public void run() {
                                new Thread(new Runnable() {
                                    @Override public void run() {
                                        String out;
                                        try { out = core.selfRepair(); }
                                        catch (Exception e) { out = "自修复失败：" + e.getMessage(); }
                                        final String msg = out;
                                        runOnUiThread(new Runnable() {
                                            @Override public void run() { Toast.makeText(host, msg, Toast.LENGTH_LONG).show(); refresh(); }
                                        });
                                    }
                                }).start();
                            }
                        });
            }
        });
        findViewById(R.id.btnLogClear).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                FeiyuDialog.confirm(host, "清空日志", "清空当前来源的日志文件？此操作不可恢复。", "清空", new Runnable() {
                    @Override public void run() {
                        new Thread(new Runnable() {
                            @Override public void run() {
                                runRoot(": > " + file);
                                runOnUiThread(new Runnable() {
                                    @Override public void run() { refresh(); Toast.makeText(host, "已清空", Toast.LENGTH_SHORT).show(); }
                                });
                            }
                        }).start();
                    }
                });
            }
        });

        updateSwitchLabel();
        I18n.localize(host);
    }

    void pageResume() {
        refresh();
    }

    private void updateSwitchLabel() {
        logStatus.setText(logSwitch.isChecked() ? "保存中 · 只在本机" : "日志已关闭 · 旧日志仍可查看");
        I18n.localize(host);
    }

    private void refresh() {
        new Thread(new Runnable() {
            @Override public void run() {
                final String out = runRoot("tail -n 400 " + file + " 2>/dev/null");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        loggingOn = Prefs.logging(host);
                        raw = out;
                        applyFilter();
                    }
                });
            }
        }).start();
    }

    private void applyFilter() {
        String q = search.getText().toString().trim().toLowerCase();
        boolean onlyErrors = errorsOnly.isChecked();
        StringBuilder sb = new StringBuilder();
        int kept = 0;
        int total = 0;
        for (String line : raw.split("\\r?\\n")) {
            if (line.isEmpty()) continue;
            total++;
            String low = line.toLowerCase();
            if (onlyErrors && !isErrorLine(low)) continue;
            if (!q.isEmpty() && !low.contains(q)) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(line);
            kept++;
        }
        current = sb.toString();
        logText.setText(current.isEmpty() ? (raw.isEmpty() ? "暂无日志" : "没有匹配的日志") : current);
        logMeta.setText("显示 " + kept + " / " + total + " 条");
        scroll.post(new Runnable() {
            @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); }
        });
        updateSwitchLabel();
    }

    private boolean isErrorLine(String low) {
        return low.contains("fail") || low.contains("error") || low.contains("失败")
                || low.contains("超时") || low.contains("异常") || low.contains("denied")
                || low.contains("not permitted") || low.contains("unavailable")
                || low.contains("exited") || low.contains("killed") || low.contains("timeout");
    }

    private String runRoot(String cmd) {
        Process p = null;
        try {
            p = new ProcessBuilder(RootShell.suPath(), "-c", cmd).redirectErrorStream(true).start();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            p.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        } finally {
            if (p != null) try { p.destroy(); } catch (Exception ignored) {}
        }
    }

}
