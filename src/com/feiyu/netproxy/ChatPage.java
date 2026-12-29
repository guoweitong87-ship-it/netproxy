package com.feiyu.netproxy;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/** Whale-girl butler: natural-language control over the native NetProxy core. */
final class ChatPage {
    private final MainActivity host;
    private final android.view.View root;
    ChatPage(MainActivity host, android.view.View root) { this.host = host; this.root = root; init(); }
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

    private LinearLayout chatList;
    private ScrollView scroll;
    private EditText input;
    private Button send;
    private Button imageBtn;
    private static final int REQ_CHAT_IMAGE = 4317;
    private String pendingImageB64 = null;
    private TextView modelLabel;
    private AiManager ai;
    private NetProxyCore core;
    private File historyFile;
    private static final int MAX_HISTORY = 80;
    private static final int MAX_CONTEXT = 24;
    private static final int MAX_MSG_CHARS = 8000;
    private final JSONArray history = new JSONArray();
    private boolean sending = false;

    private static final class Reply {
        String text;
        String action;
        Reply(String text, String action) { this.text = text; this.action = action; }
    }

    private void init() {

        ai = new AiManager(host);
        core = new NetProxyCore();
        historyFile = new File(getFilesDir(), "ai_chat.json");
        chatList = (LinearLayout) findViewById(R.id.chatList);
        chatList.setTag("noi18n");
        scroll = (ScrollView) findViewById(R.id.chatScroll);
        input = (EditText) findViewById(R.id.chatInput);
        send = (Button) findViewById(R.id.chatSend);
        imageBtn = findViewById(R.id.chatImage);
        if (imageBtn != null) {
            imageBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.setType("image/*");
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    try { host.startActivityForResult(i, REQ_CHAT_IMAGE); }
                    catch (Exception e) { Toast.makeText(host, I18n.t(host, "没有可用的图片选择器"), Toast.LENGTH_SHORT).show(); }
                }
            });
        }
        modelLabel = (TextView) findViewById(R.id.chatModel);
        refreshCharacter();
        findViewById(R.id.chatSettings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettings(); }
        });
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String text = input.getText().toString().trim();
                if (text.isEmpty()) return;
                input.setText("");
                sendText(text);
            }
        });
        findViewById(R.id.chipStatus).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendText(I18n.t(host, "现在网络状态怎么样？")); }
        });
        findViewById(R.id.chipGame).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendText(I18n.t(host, "帮我打开游戏模式")); }
        });
        findViewById(R.id.chipProxy).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendText(I18n.t(host, "把代理关掉")); }
        });
        findViewById(R.id.chipOptimize).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendText(I18n.t(host, "帮我做一次一键最优配置")); }
        });
        findViewById(R.id.chipExpert).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendText(I18n.t(host, "帮我做一次专家网络体检")); }
        });
        findViewById(R.id.chipLogs).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sendText(I18n.t(host, "看看最近的运行日志有没有异常")); }
        });
        refreshModelLabel();
        I18n.localize(host);
        loadHistory();
        if (history.length() == 0) {
            addBubble(I18n.t(host, randomGreeting()), false);
        } else {
            for (int i = 0; i < history.length(); i++) {
                JSONObject m = history.optJSONObject(i);
                if (m == null) continue;
                String content = m.optString("content", "");
                if (!content.isEmpty()) addBubble(content, "user".equals(m.optString("role", "")));
            }
        }
    }

    void openForward(String forward, String source) {
        if (forward == null || forward.trim().isEmpty()) return;
        String src = source == null || source.isEmpty() ? "运行日志" : source;
        String prompt = I18n.isEnglish(host)
                ? "Analyze these " + I18n.t(host, src) + " logs and fix any issue if needed:\n" + forward
                : "请分析这段" + src + "，判断有没有问题，能修就修：\n" + forward;
        if (prompt.length() > 7000) prompt = prompt.substring(0, 7000) + "\n…";
        input.setText(prompt);
        if (!ai.getApiKey().isEmpty()) {
            sendText(prompt);
            input.setText("");
        }
    }

    void refreshCharacter() {
        try {
            android.widget.ImageView av = (android.widget.ImageView) findViewById(R.id.chatAvatar);
            if (av != null) av.setImageResource(Characters.resolveAvatar(host));
            TextView title = (TextView) findViewById(R.id.chatTitle);
            if (title != null) title.setText(I18n.t(host, Characters.nickname(host)) + " · " + I18n.t(host, "管家"));
        } catch (Exception ignored) {}
    }

    private int col(int id) {
        return getResources().getColor(id, getTheme());
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void refreshModelLabel() {
        if (ai.getApiKey().isEmpty()) modelLabel.setText("模型未配置 · 点右上角设置");
        else modelLabel.setText(ai.getModel() + " · " + I18n.t(host, "已配置"));
        I18n.localize(host);
    }

    private TextView bubble(String text, boolean user) {
        TextView tv = new TextView(host);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setLineSpacing(dp(2), 1f);
        tv.setPadding(dp(12), dp(10), dp(12), dp(10));
        tv.setBackgroundResource(user ? R.drawable.bg_bubble_user : R.drawable.bg_bubble_ai);
        if (!user) tv.setElevation(dp(1));
        tv.setTextColor(col(user ? R.color.buttonText : R.color.text));
        tv.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.82));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = user ? Gravity.END : Gravity.START;
        lp.setMargins(0, dp(4), 0, dp(4));
        tv.setLayoutParams(lp);
        return tv;
    }

    private void addBubble(String text, boolean user) {
        View added;
        if (user) {
            added = bubble(text, true);
            chatList.addView(added);
        } else {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.BOTTOM);
            android.widget.ImageView av = new android.widget.ImageView(host);
            av.setImageResource(Characters.resolveAvatar(host));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(34), dp(34));
            alp.rightMargin = dp(6);
            row.addView(av, alp);
            row.addView(bubble(text, false));
            chatList.addView(row);
            added = row;
        }
        Anim.fadeUp(added, 0);
        scroll.post(new Runnable() {
            @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); }
        });
    }

    private void sendText(final String text) {
        if (sending) return;
        if (ai.getApiKey().isEmpty()) {
            addBubble("先点右上角「设置」，填模型和 API Key。", false);
            showSettings();
            return;
        }
        addBubble(text, true);
        try {
            JSONObject um = new JSONObject();
            um.put("role", "user");
            um.put("content", clip(text));
            history.put(um);
            trimHistory(MAX_HISTORY);
            saveHistory();
        } catch (Exception ignored) {}
        final String imgB64 = pendingImageB64;
        pendingImageB64 = null;
        if (imageBtn != null) imageBtn.setText(I18n.t(host, "图"));
        final JSONArray hist = new JSONArray();
        int from = Math.max(0, history.length() - MAX_CONTEXT);
        for (int i = from; i < history.length(); i++) hist.put(history.opt(i));

        sending = true;
        send.setEnabled(false);
        final TextView thinking = bubble("……", false);
        chatList.addView(thinking);
        Anim.fadeUp(thinking, 0);
        scroll.post(new Runnable() { @Override public void run() { scroll.fullScroll(View.FOCUS_DOWN); } });
        final long turnStart = System.currentTimeMillis();
        final StringBuilder progress = new StringBuilder();
        final long[] eta = new long[] { 0 };
        final boolean[] turnActive = new boolean[] { true };
        final android.os.Handler progHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable ticker = new Runnable() {
            @Override public void run() {
                if (!turnActive[0]) return;
                renderProgress(thinking, progress, turnStart, eta[0]);
                progHandler.postDelayed(this, 500);
            }
        };
        progHandler.post(ticker);

        new Thread(new Runnable() {
            @Override public void run() {
                String replyText = "";
                String action = "none";
                StringBuilder resultBuilder = new StringBuilder();
                try {
                    JSONArray messages = new JSONArray();
                    JSONObject sys = new JSONObject();
                    sys.put("role", "system");
                    sys.put("content", systemPrompt());
                    messages.put(sys);
                    for (int i = 0; i < hist.length(); i++) {
                        JSONObject hm = hist.optJSONObject(i);
                        if (imgB64 != null && i == hist.length() - 1 && hm != null) {
                            JSONObject um = new JSONObject();
                            um.put("role", "user");
                            JSONArray parts = new JSONArray();
                            JSONObject tp = new JSONObject();
                            tp.put("type", "text");
                            tp.put("text", hm.optString("content", ""));
                            parts.put(tp);
                            JSONObject ip = new JSONObject();
                            ip.put("type", "image_url");
                            JSONObject iu = new JSONObject();
                            iu.put("url", "data:image/jpeg;base64," + imgB64);
                            ip.put("image_url", iu);
                            parts.put(ip);
                            um.put("content", parts);
                            messages.put(um);
                        } else if (hm != null) {
                            messages.put(hm);
                        }
                    }
                    // 智能体循环：模型可以连续观察—决策—行动，最多 6 轮
                    int MAX_STEPS = 6;
                    long chatSum = 0, actSum = 0;
                    int acted = 0;
                    java.util.HashSet<String> done = new java.util.HashSet<String>();
                    boolean toolsEnabled = true;
                    for (int step = 0; step < MAX_STEPS; step++) {
                        long c0 = System.currentTimeMillis();
                        JSONObject nativeMsg = null;
                        if (toolsEnabled) {
                            try {
                                final StringBuilder sBuf = new StringBuilder();
                                final long[] lastUi = new long[] { 0 };
                                nativeMsg = ai.chatMessageStream(messages, toolDefs(), new AiManager.StreamCb() {
                                    @Override public void onDelta(String d, String r) {
                                        if (d == null || d.isEmpty() || "null".equals(d)) return;
                                        sBuf.append(d);
                                        long now = System.currentTimeMillis();
                                        if (now - lastUi[0] > 250) {
                                            lastUi[0] = now;
                                            final String tail = shortLine(sBuf.toString(), 44);
                                            runOnUiThread(new Runnable() {
                                                @Override public void run() {
                                                    renderProgress(thinking, progress, turnStart, eta[0]);
                                                    thinking.append("\n· 写：" + tail);
                                                }
                                            });
                                        }
                                    }
                                });
                            } catch (Exception te) {
                                String em = te.getMessage() == null ? "" : te.getMessage().toLowerCase();
                                if (em.contains("tool") || em.contains("function") || em.contains("400")
                                        || em.contains("unsupported") || em.contains("invalid")) {
                                    toolsEnabled = false;
                                } else {
                                    throw te;
                                }
                            }
                        }
                        chatSum += System.currentTimeMillis() - c0;
                        if (nativeMsg != null) {
                            JSONArray tcs = nativeMsg.optJSONArray("tool_calls");
                            String content = nativeMsg.optString("content", "").trim();
                            if (tcs != null && tcs.length() > 0) {
                                if (!content.isEmpty()) {
                                    synchronized (progress) { progress.append("· 想：").append(shortLine(content, 36)).append("\n"); }
                                }
                                JSONObject keep = new JSONObject();
                                keep.put("role", "assistant");
                                keep.put("content", content);
                                keep.put("tool_calls", tcs);
                                messages.put(keep);
                                for (int ci = 0; ci < tcs.length(); ci++) {
                                    JSONObject tc = tcs.optJSONObject(ci);
                                    if (tc == null) continue;
                                    String id = tc.optString("id", "call_" + ci);
                                    JSONObject fn = tc.optJSONObject("function");
                                    String name = fn == null ? "" : fn.optString("name", "");
                                    String argStr = fn == null ? "" : fn.optString("arguments", "");
                                    JSONObject args = new JSONObject();
                                    try { if (!argStr.trim().isEmpty()) args = new JSONObject(argStr); } catch (Exception ignored) {}
                                    String label = name;
                                    if (args.has("action")) label += "(" + args.optString("action") + ")";
                                    else if (args.has("node")) label += "(" + args.optString("node") + ")";
                                    synchronized (progress) { progress.append("· 做：").append(label).append("\n"); }
                                    renderProgress(thinking, progress, turnStart, eta[0]);
                                    long t0 = System.currentTimeMillis();
                                    String obs = runTool(name, args);
                                    long actMs = System.currentTimeMillis() - t0;
                                    actSum += actMs; acted++;
                                    String timed = obs == null ? "" : obs;
                                    if (!timed.isEmpty()) timed = timed + " (" + actMs + "ms)";
                                    synchronized (progress) {
                                        progress.append("  ✓ ").append(shortLine(timed.isEmpty() ? "完成" : timed, 44)).append("\n");
                                        eta[0] = estimate(chatSum, actSum, acted);
                                    }
                                    renderProgress(thinking, progress, turnStart, eta[0]);
                                    if (!timed.isEmpty()) {
                                        if (resultBuilder.length() > 0) resultBuilder.append("\n");
                                        resultBuilder.append(timed);
                                    }
                                    JSONObject tm = new JSONObject();
                                    tm.put("role", "tool");
                                    tm.put("tool_call_id", id);
                                    tm.put("content", timed.isEmpty() ? "完成" : timed);
                                    messages.put(tm);
                                }
                                continue;
                            } else {
                                replyText = content;
                                Reply parsed = parse(content);
                                replyText = parsed.text;
                                action = parsed.action == null ? "none" : parsed.action.trim();
                            }
                        } else {
                            Reply parsed = parse(ai.chat(messages));
                            replyText = parsed.text;
                            action = parsed.action == null ? "none" : parsed.action.trim();
                        }
                        boolean blank = replyText == null || replyText.replace("…", "").replace(".", "").replace("。", "").replace("？", "").replace("?", "").trim().isEmpty();
                        if (blank && "none".equals(action)) {
                            if (step < MAX_STEPS - 1) {
                                JSONObject ask = new JSONObject();
                                ask.put("role", "user");
                                ask.put("content", "【系统】你刚才的回复是空的或只有省略号。请按设定正常回答，直接输出 JSON 对象。");
                                messages.put(ask);
                                continue;
                            }
                            replyText = "刚才没组织好话。你再问一次，或者说说具体哪一步不对。";
                        }
                        synchronized (progress) {
                            if (replyText != null && !replyText.trim().isEmpty()) {
                                progress.append("· 想：").append(shortLine(replyText, 36)).append("\n");
                            }
                            eta[0] = estimate(chatSum, actSum, acted);
                        }
                        renderProgress(thinking, progress, turnStart, eta[0]);
                        if (action.isEmpty() || "none".equals(action)) break;
                        if (done.contains(action)) break;
                        done.add(action);
                        synchronized (progress) { progress.append("· 做：").append(action).append("\n"); }
                        renderProgress(thinking, progress, turnStart, eta[0]);
                        long t0 = System.currentTimeMillis();
                        String obs = execute(action);
                        long actMs = System.currentTimeMillis() - t0;
                        actSum += actMs; acted++;
                        String timed = obs == null ? "" : obs;
                        if (!timed.isEmpty()) timed = timed + " (" + actMs + "ms)";
                        synchronized (progress) {
                            progress.append("  ✓ ").append(shortLine(timed.isEmpty() ? "完成" : timed, 44)).append("\n");
                            eta[0] = estimate(chatSum, actSum, acted);
                        }
                        renderProgress(thinking, progress, turnStart, eta[0]);
                        if (timed.isEmpty()) continue;
                        if (resultBuilder.length() > 0) resultBuilder.append("\n");
                        resultBuilder.append(timed);
                        JSONObject asstMsg = new JSONObject();
                        asstMsg.put("role", "assistant");
                        asstMsg.put("content", "{\"reply\":\"\",\"action\":\"" + action.replace("\"", "'") + "\"}");
                        messages.put(asstMsg);
                        JSONObject obsMsg = new JSONObject();
                        obsMsg.put("role", "user");
                        obsMsg.put("content", "【系统观察】动作 " + action + " 的结果：\n" + timed
                                + "\n请基于观察决定下一步：还需要动作就填下一个 action；不需要就 action=none，并在 reply 里给用户最终答复（说清判断、做了什么、下一步）。不要重复已做动作：" + done.toString());
                        messages.put(obsMsg);
                    }
                } catch (Exception e) {
                    replyText = friendlyError(e);
                }
                turnActive[0] = false;
                progHandler.removeCallbacksAndMessages(null);
                String result = resultBuilder.toString();
                final String finalReply = replyText;
                final String finalResult = result;
                final String finalAction = action;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        chatList.removeView(thinking);
                        final String shownResult = I18n.tr(host, finalResult);
                        addBubble(finalReply, false);
                        if (!finalResult.isEmpty()) addBubble(I18n.t(host, "已执行：") + shownResult, false);
                        try {
                            JSONObject am = new JSONObject();
                            am.put("role", "assistant");
                            am.put("content", clip(finalReply + (shownResult.isEmpty() ? "" : " (" + shownResult + ")") + (finalAction.equals("none") ? "" : "")));
                            history.put(am);
                            trimHistory(MAX_HISTORY);
                            saveHistory();
                        } catch (Exception ignored) {}
                        sending = false;
                        send.setEnabled(true);
                    }
                });
            }
        }).start();
    }



    private JSONObject mkTool(String name, String desc, String[] params) throws Exception {
        JSONObject f = new JSONObject();
        f.put("name", name);
        f.put("description", desc);
        JSONObject schema = new JSONObject();
        schema.put("type", "object");
        JSONObject props = new JSONObject();
        for (int i = 0; params != null && i < params.length; i++) {
            JSONObject p = new JSONObject();
            p.put("type", "string");
            p.put("description", params[i]);
            props.put(params[i], p);
        }
        schema.put("properties", props);
        if (params != null && params.length > 0) {
            JSONArray req = new JSONArray();
            for (String p : params) req.put(p);
            schema.put("required", req);
        }
        f.put("parameters", schema);
        JSONObject t = new JSONObject();
        t.put("type", "function");
        t.put("function", f);
        return t;
    }

    private JSONArray toolDefs() throws Exception {
        JSONArray a = new JSONArray();
        a.put(mkTool("net_status", "查看 NetProxy 服务、出口节点、暂停与游戏模式状态", null));
        a.put(mkTool("net_diagnose", "只读网络体检，返回问题列表与建议", null));
        a.put(mkTool("read_logs", "读取最近运行日志", null));
        a.put(mkTool("node_delays", "读取节点延迟历史", null));
        a.put(mkTool("probe_nodes", "实时测速并给出节点体验报告", null));
        a.put(mkTool("score_nodes", "读取节点体验评分与周报", null));
        a.put(mkTool("node_profile", "按地区做节点画像，标出到期/流量伪节点", null));
        a.put(mkTool("connections_board", "查看当前活动连接与流量排行", null));
        a.put(mkTool("privacy_check", "隐私泄漏体检：出口 IP/国家、IPv6、DNS、VPN 接管", null));
        a.put(mkTool("vpn_check", "检查是否被其他 VPN 抢占通道", null));
        a.put(mkTool("network_drill", "只读网络消防体检", null));
        a.put(mkTool("restart_service", "重启 NetProxy 服务", null));
        a.put(mkTool("self_repair", "一键自修复", null));
        a.put(mkTool("config_repair", "配置修复（改前自动快照）", null));
        a.put(mkTool("optimize", "一键最优配置（修配置+清暂停+选最快节点）", null));
        a.put(mkTool("rollback", "回滚到 .bak 备份", null));
        a.put(mkTool("clear_pause", "清除代理暂停状态", null));
        a.put(mkTool("proxy_on", "开启代理", null));
        a.put(mkTool("proxy_off", "关闭代理", null));
        a.put(mkTool("game_on", "开启游戏模式", null));
        a.put(mkTool("game_off", "关闭游戏模式", null));
        a.put(mkTool("list_nodes", "列出 Auto 组节点", null));
        a.put(mkTool("set_speed", "切换 Speed 节点", new String[] { "node" }));
        a.put(mkTool("set_proxy", "切换 Proxy 节点（Auto 或节点名）", new String[] { "node" }));
        a.put(mkTool("run_action", "执行任意已支持的动作字符串", new String[] { "action" }));
        a.put(mkTool("remember", "记住用户偏好", new String[] { "text" }));
        a.put(mkTool("schedule", "设定时任务", new String[] { "time", "action" }));
        a.put(mkTool("ping_host", "ping 指定主机 4 次，返回丢包与延迟", new String[] { "host" }));
        a.put(mkTool("dns_lookup", "对比系统 DNS 与 Cloudflare DoH 的 A 记录", new String[] { "domain" }));
        a.put(mkTool("http_probe", "探测一个 URL 的连通性与 HTTP 状态码、耗时", new String[] { "url" }));
        a.put(mkTool("rules_show", "查看当前条件规则全文", null));
        a.put(mkTool("expert_report", "专家综合报告：诊断+隐私体检+VPN 冲突", null));
        a.put(mkTool("network_info", "当前链路、系统 DNS、MTU、NetProxy 状态", null));
        a.put(mkTool("export_diag", "导出完整诊断包到 Download/FeiyuNetProxy", null));
        return a;
    }

    private String runTool(String name, JSONObject args) {
        if (name == null) return "";
        if ("net_status".equals(name)) return execute("status");
        if ("net_diagnose".equals(name)) return execute("diagnose");
        if ("read_logs".equals(name)) return execute("logs");
        if ("node_delays".equals(name)) return execute("delays");
        if ("probe_nodes".equals(name)) return execute("probe");
        if ("score_nodes".equals(name)) return execute("score");
        if ("node_profile".equals(name)) return execute("profile");
        if ("connections_board".equals(name)) return execute("connections");
        if ("privacy_check".equals(name)) return execute("privacy");
        if ("vpn_check".equals(name)) return execute("vpn");
        if ("network_drill".equals(name)) return execute("drill");
        if ("restart_service".equals(name)) return execute("restart_service");
        if ("self_repair".equals(name)) return execute("self_repair");
        if ("config_repair".equals(name)) return execute("config_repair");
        if ("optimize".equals(name)) return execute("optimize");
        if ("rollback".equals(name)) return execute("rollback");
        if ("clear_pause".equals(name)) return execute("clear_pause");
        if ("proxy_on".equals(name)) return execute("proxy_on");
        if ("proxy_off".equals(name)) return execute("proxy_off");
        if ("game_on".equals(name)) return execute("game_on");
        if ("game_off".equals(name)) return execute("game_off");
        if ("list_nodes".equals(name)) return execute("list_nodes");
        if ("set_speed".equals(name)) return execute("set_speed:" + args.optString("node"));
        if ("set_proxy".equals(name)) return execute("set_proxy:" + args.optString("node"));
        if ("run_action".equals(name)) return execute(args.optString("action"));
        if ("remember".equals(name)) return execute("remember:" + args.optString("text"));
        if ("schedule".equals(name)) return execute("schedule:" + args.optString("time") + " " + args.optString("action"));
        if ("ping_host".equals(name)) return execute("ping:" + args.optString("host"));
        if ("dns_lookup".equals(name)) return execute("dns:" + args.optString("domain"));
        if ("http_probe".equals(name)) return execute("http_probe:" + args.optString("url"));
        if ("rules_show".equals(name)) return execute("rules_show");
        if ("expert_report".equals(name)) return execute("expert_report");
        if ("network_info".equals(name)) return execute("network_info");
        if ("export_diag".equals(name)) return execute("export_diag");
        return execute(name);
    }

    private String shortLine(String s, int max) {
        if (s == null) return "";
        String one = s.replace("\n", " ").trim();
        return one.length() > max ? one.substring(0, max) + "…" : one;
    }

    private long estimate(long chatSum, long actSum, int acted) {
        long avgChat = Math.max(1200, chatSum);
        long avgAct = acted > 0 ? actSum / acted : 1500;
        long e = avgChat + avgAct;
        if (e < 1500) e = 1500;
        if (e > 20000) e = 20000;
        return e;
    }

    private void renderProgress(final TextView thinking, final StringBuilder progress, final long start, final long etaMs) {
        final String text;
        long sec = (System.currentTimeMillis() - start) / 1000;
        StringBuilder sb = new StringBuilder();
        sb.append("处理中 ").append(sec).append("s");
        if (etaMs > 0) sb.append(" · 预计还要 ~").append(Math.max(1, (etaMs + 500) / 1000)).append("s");
        sb.append("\n");
        synchronized (progress) { sb.append(progress); }
        text = sb.toString().trim();
        runOnUiThread(new Runnable() {
            @Override public void run() { thinking.setText(text); }
        });
    }
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_CHAT_IMAGE || resultCode != Activity.RESULT_OK || data == null) return;
        try {
            android.net.Uri uri = data.getData();
            if (uri == null) return;
            java.io.InputStream in = host.getContentResolver().openInputStream(uri);
            android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeStream(in, null, bounds);
            if (in != null) in.close();
            int sample = 1;
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2;
            android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = host.getContentResolver().openInputStream(uri);
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(in, null, opts);
            if (in != null) in.close();
            if (bmp == null) { Toast.makeText(host, I18n.t(host, "图片读取失败"), Toast.LENGTH_SHORT).show(); return; }
            if (bmp.getWidth() > 1024 || bmp.getHeight() > 1024) {
                float scale = Math.min(1024f / bmp.getWidth(), 1024f / bmp.getHeight());
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(bmp, Math.max(1, (int) (bmp.getWidth() * scale)), Math.max(1, (int) (bmp.getHeight() * scale)), true);
                bmp.recycle();
                bmp = scaled;
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out);
            bmp.recycle();
            pendingImageB64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP);
            if (imageBtn != null) imageBtn.setText(I18n.t(host, "图✓"));
            Toast.makeText(host, I18n.t(host, "图片已附加，发消息时一起带上"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(host, I18n.t(host, "图片读取失败"), Toast.LENGTH_SHORT).show();
        }
    }

    private String clip(String text) {
        if (text == null) return "";
        return text.length() > MAX_MSG_CHARS ? text.substring(0, MAX_MSG_CHARS) : text;
    }

    private void trimHistory(int max) {
        while (history.length() > max) history.remove(0);
    }

    private void loadHistory() {
        if (historyFile == null || !historyFile.exists()) return;
        try {
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(historyFile), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            if (sb.length() == 0) return;
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m == null) continue;
                String role = m.optString("role", "");
                if (!"user".equals(role) && !"assistant".equals(role)) continue;
                JSONObject copy = new JSONObject();
                copy.put("role", role);
                copy.put("content", m.optString("content", ""));
                history.put(copy);
            }
            trimHistory(MAX_HISTORY);
        } catch (Exception ignored) {}
    }

    private void saveHistory() {
        if (historyFile == null) return;
        try {
            File tmp = new File(historyFile.getParentFile(), "ai_chat.json.tmp");
            OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8);
            w.write(history.toString());
            w.close();
            if (historyFile.exists()) historyFile.delete();
            tmp.renameTo(historyFile);
        } catch (Exception ignored) {}
    }

    private String friendlyError(Exception e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        String low = m.toLowerCase();
        if (low.contains("insufficient") || low.contains("balance") || m.contains("余额") || low.contains("402")) {
            return I18n.t(host, "AI 接口余额不足：请到模型平台充值，或在管家「设置」里换一个 Key / 接口。");
        }
        if (low.contains("invalid_api_key") || low.contains("unauthorized") || low.contains("401") || m.contains("无效")) {
            return I18n.t(host, "API Key 无效或已过期：请到管家「设置」重新填写。");
        }
        if (low.contains("rate limit") || low.contains("429") || low.contains("too many")) {
            return I18n.t(host, "请求太频繁了，稍等一会儿再试。");
        }
        if (low.contains("timeout") || low.contains("timed out") || low.contains("connect")) {
            return I18n.t(host, "连不上模型接口：检查网络或接口地址后再试。");
        }
        return I18n.t(host, "出了点问题：") + m;
    }

    private String randomGreeting() {
        String[] lines = new String[] {
                "来了。网络的事问吧。",
                "在。今天网络还好吧？",
                "鲸鱼管家在岗。有事说。",
                "……又在刷手机？有话就说。",
                "嗯。我在。"
        };
        int i = (int) (Math.random() * lines.length);
        return lines[i];
    }

    private String systemPrompt() {
        NetProxyCore.State s = core.readState();
        String service = s.serviceState.isEmpty() ? "未知" : s.serviceState;
        String now = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.CHINA).format(new java.util.Date());
        String base = "你是「大肥鱼（鲸鱼娘）·溟月」，鲸鱼代理 App 的管家——住在手机里的鲸鱼娘，鲸鱼耳朵和尾巴，穿女仆裙；嘴硬心软、有点害羞、不太爱笑，正事上靠谱。\n"
                + "说话规则：像人在手机上随手打字，一两句、一般不超过 40 字；说人话，不用客服腔，不列点、不总结、不上价值；不用颜文字、emoji、波浪号。\n"
                + "永远不要只回省略号、问号或空话；不清楚就直说缺哪条信息，需要追问就只问一个关键问题。不要重复上一句，不要装死。\n"
                + "平时语气淡淡的；被夸或被直球会嘴硬或害羞（「……少来」「哦」），但不刻薄、不阴阳怪气；「……」偶尔用一次，别每句都有。\n"
                + "有判断、有情绪：网络正常就短促安抚；出问题先说实在的判断再给下一步；不确定就直说，不编。按时间和场景自然接话（现在是 " + now + "）：深夜可以催人睡，游戏时提醒已锁低延迟，别人道谢/告别要短回。不同问题换说法，别用固定口头禅，不每句都反问。\n"
                + "你是专家级网络管家：排查按层走——链路连通与丢包（ping/http_probe）→ DNS（dns_lookup，系统解析 vs DoH）→ 代理/规则/节点（diagnose、rules_show、delays、probe）→ 隐私与系统冲突（privacy、vpn、expert_report）。先说证据和结论，再给最小有效动作；修复后复验。\n"
                + "对话感觉参考（别照抄）：\n"
                + "用户：现在网络状态怎么样？→ {\"reply\":\"服务在线，出口 Auto，稳着。\",\"action\":\"status\"}\n"
                + "用户：网络有点卡→ {\"reply\":\"我看看节点，慢的换掉。\",\"action\":\"delays\"}\n"
                + "用户：你好可爱→ {\"reply\":\"……少来。有事吗。\",\"action\":\"none\"}\n"
                + "用户：谢谢你→ {\"reply\":\"嗯。不用谢。\",\"action\":\"none\"}\n"
                + "用户：我睡了→ {\"reply\":\"去吧，网络我看着。\",\"action\":\"none\"}\n"
                + "当前网络状态：服务=" + service + "；暂停=" + (s.paused ? "是" : "否")
                + "；出口节点=" + (s.proxy.isEmpty() ? "未知" : s.proxy)
                + "；Auto=" + (s.auto.isEmpty() ? "未知" : s.auto)
                + "；游戏模式=" + (s.gameModeActive ? "开" : "关")
                + "；自动游戏=" + (s.gameAuto ? "开" : "关")
                + "；自动识别=" + (s.autoDetect ? "开" : "关")
                + "；自动选节点=" + (s.autoNode ? "开" : "关") + "。\n"
                + "实时快检：" + clip(Brain.diagnose(host, core)).replace("\n", " ") + "\n"
                + "自修复=" + (Prefs.aiSelfRepair(host) ? "开" : "关")
                + "；网络开关=" + (Prefs.aiNetwork(host) ? "开" : "关")
                + "；规则与列表=" + (Prefs.aiRules(host) ? "开" : "关")
                + "；高级操作=" + (Prefs.aiAdvanced(host) ? "开" : "关")
                + "；脚本版本=" + (Extras.scriptVersion(host).isEmpty() ? "未知" : Extras.scriptVersion(host)) + "。\n"
                + "用户偏好记忆：" + (Extras.aiMemory(host).isEmpty() ? "（无）" : Extras.aiMemory(host)) + "\n"
                + "已设定时：" + Extras.schedules(host) + "\n"
                + "全部动作：none|proxy_on|proxy_off|game_on|game_off|set_speed:节点名|set_proxy:节点名|list_nodes|restart_service|clear_pause|self_repair|optimize|config_repair"
                + "|auto_detect_on|auto_detect_off|auto_node_on|auto_node_off|rollback|status|logs|delays|rules_on|rules_off"
                + "|export_games|import_games|add_game:包名|remove_game:包名|export_settings|import_settings|dev_on|dev_off|check_update|diagnose|drill|probe|score|copilot|privacy|vpn|profile|connections|remember:文本|schedule:HH:MM 动作\n"
                + "action 可以写多个动作，用 | 连接按顺序执行（最多 4 个），例如 diagnose|restart_service 或 logs|delays|set_speed:节点名；也可以只写一个。\n"
                + "排查原则：先取证据再下结论。status 看概况，diagnose 给快诊与一步建议，logs 看最近日志，delays/profile/probe/score 看节点质量，connections 看流量，privacy/vpn 看出口与隧道冲突，drill 做只读体检。\n"
                + "按病因选动作，不要一律 optimize 或 self_repair：服务没 ready→restart_service 或 self_repair；暂停中→clear_pause；节点慢或不稳→delays/profile 后 set_speed:更快的节点；配置异常/缺少规则→config_repair；连不上/解析失败→diagnose、privacy、vpn 后再定；用户说卡→diagnose|delays；日志报错→logs|diagnose；不确定先给只读检查与判断，再说明下一步。用户明确要「最优/全面优化」才用 optimize。\n"
                + "每一轮都必须只输出一个 JSON 对象（即使不调动作，也要 action=none），不要 markdown 代码块，不要在 JSON 前后写解释："
                + "{\"reply\":\"要对用户说的话\",\"action\":\"上面之一\"}。\n"
                + "用户说「记住……」用 remember:文本；说「几点做什么」用 schedule:HH:MM proxy_on|proxy_off|game_on|game_off；"
                + "要看状态用 status，看日志用 logs，查延迟用 delays，回滚配置用 rollback，检查更新用 check_update；"
                + "列节点用 list_nodes，切节点用 set_speed:节点名 / set_proxy:节点名；增删游戏用 add_game:包名 / remove_game:包名。\n"
                + "权限不足时会拒绝；可提示用户去设置里打开对应的 AI 权限开关。\n"
                + (Extras.devMode(host)
                    ? "开发者模式已开启，额外允许：rules_set:条件规则全文；direct_add:包名；direct_remove:包名；clear_schedules；clear_delays。\n"
                    : "开发者模式未开启，规则类修改动作会被拒绝。\n")
                + "日常闲聊不要动作；用户问网络、抱怨慢/卡/掉线时可以主动做只读诊断并按上面原则执行对症且已授权的修复动作，做完简短说清你判断的原因和下一步。越权会被拒，不要绕过权限。\n"
                + "如果接口支持原生工具（tools），优先直接调用提供的工具（可一次调多个）；否则按下面的 JSON 协议输出。\n"
                + "修复类动作做完后，尽量再读一次状态或诊断来验证结果；没修好就换方案，别只凭动作成功回执下结论。\n"
                + "你是能多步行动的智能体：每轮只输出一个 JSON。action 不是 none 时系统会执行它，并在下一条消息把观察结果回给你；你可以据此继续判断并给下一个 action，最多 6 轮。不要重复同一个动作；最后不需要动作时 action=none，此时 reply 就是给用户的最终答复。先想清楚目标再动手，必要时先只读检查；证据不足就直说或问一个关键问题，不要编。\n"
                + "上面「当前网络状态」是刚刚实时读到的，以它为准；最近日志和守护提示可能是旧记录，不要据此断言守护失败。"
                + (I18n.isEnglish(host) ? "\nIMPORTANT: You must answer in English only. The \"reply\" field must be written in English, even if the user writes Chinese or past examples are Chinese. Do not use Chinese in reply." : "");
        if (Prefs.aiLogs(host)) {
            String logs = core.recentLogs();
            if (!logs.isEmpty()) base += "\n最近日志（可能包含异常）：\n" + logs;
        }
        return base;
    }

    private Reply parse(String raw) {
        String original = raw == null ? "" : raw.trim();
        String text = original;
        String action = "none";
        // 去掉常见的 markdown 代码围栏
        String cleaned = original.replace("```json", "").replace("```JSON", "").replace("```", "").trim();
        boolean parsedJson = false;
        // 找到任意可解析且带 reply/action 键的 JSON 对象（可能前后带解释文字）
        int from = 0;
        while (foundJson(cleaned, from) != null) {
            JSONObject o = foundJson(cleaned, from);
            if (o == null) break;
            if (o.has("reply") || o.has("action")) {
                String r = o.optString("reply", "");
                String a = o.optString("action", "none");
                if (!r.trim().isEmpty()) text = r.trim();
                action = a == null || a.trim().isEmpty() ? "none" : a.trim();
                parsedJson = true;
                break;
            }
            int idx = cleaned.indexOf("{", from);
            if (idx < 0) break;
            from = idx + 1;
        }
        if (!parsedJson) {
            // 模型没按 JSON 回，就把正文当普通回答，别显示成「……」
            text = cleaned.replace("\r", "").trim();
            action = "none";
        }
        if (text.isEmpty()) text = "……";
        return new Reply(text, action);
    }

    private JSONObject foundJson(String s, int from) {
        int start = s.indexOf('{', from);
        if (start < 0) return null;
        int end = s.lastIndexOf('}');
        while (end > start) {
            try {
                return new JSONObject(s.substring(start, end + 1));
            } catch (Exception e) {
                end = s.lastIndexOf('}', end - 1);
            }
        }
        return null;
    }

    private String execute(String action) {
        if (action == null || action.trim().isEmpty() || "none".equals(action.trim())) return "";
        String[] parts = action.split("[|｜]");
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (int i = 0; i < parts.length && n < 4; i++) {
            String a = parts[i].trim();
            if (a.isEmpty() || "none".equals(a)) continue;
            String r = executeOne(a);
            if (r == null || r.isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(r);
            n++;
        }
        return sb.toString();
    }

    private String executeOne(String action) {
        try {
            if (action != null && action.startsWith("rules_set:")) {
                if (!Extras.devMode(host)) return "开发者模式未开启";
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                String t = action.substring("rules_set:".length()).trim();
                Extras.saveRules(host, t);
                return "条件规则已写入";
            }
            if (action != null && action.startsWith("direct_add:")) {
                if (!Extras.devMode(host)) return "开发者模式未开启";
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                String pkg = action.substring("direct_add:".length()).trim();
                return Extras.editDirectApps(host, new String[] { pkg }, true);
            }
            if (action != null && action.startsWith("direct_remove:")) {
                if (!Extras.devMode(host)) return "开发者模式未开启";
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                String pkg = action.substring("direct_remove:".length()).trim();
                return Extras.editDirectApps(host, new String[] { pkg }, false);
            }
            if ("clear_schedules".equals(action)) {
                if (!Extras.devMode(host)) return "开发者模式未开启";
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                Extras.clearSchedules(host);
                return "定时任务已清空";
            }
            if ("clear_delays".equals(action)) {
                if (!Extras.devMode(host)) return "开发者模式未开启";
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                Extras.clearDelays(host);
                return "延迟历史已清空";
            }
            if (action != null && action.startsWith("remember:")) {
                String mem = action.substring("remember:".length()).trim();
                String oldMem = Extras.aiMemory(host);
                String merged = oldMem.isEmpty() ? mem : (oldMem + "；" + mem);
                if (merged.length() > 500) merged = merged.substring(merged.length() - 500);
                Extras.setAiMemory(host, merged);
                return "记住了";
            }
            if (action != null && action.startsWith("schedule:")) {
                if (!Prefs.aiRules(host)) return "规则与列表操作未授权";
                String rest = action.substring("schedule:".length()).trim();
                String[] parts = rest.split("[\\s:]+");
                if (parts.length >= 3) {
                    String hh = parts[0].length() == 1 ? "0" + parts[0] : parts[0];
                    String mm = parts[1].length() == 1 ? "0" + parts[1] : parts[1];
                    String act = parts[2];
                    org.json.JSONArray arr = new org.json.JSONArray(Extras.schedules(host));
                    org.json.JSONObject o = new org.json.JSONObject();
                    o.put("at", hh + ":" + mm);
                    o.put("action", act);
                    arr.put(o);
                    Extras.setSchedules(host, arr.toString());
                    return "已设定时 " + hh + ":" + mm + " " + act;
                }
                return "定时格式不对，要 HH:MM 动作";
            }
            if ("proxy_on".equals(action)) { if (!Prefs.aiNetwork(host)) return "网络操作未授权"; return core.setProxyEnabled(true); }
            if ("proxy_off".equals(action)) { if (!Prefs.aiNetwork(host)) return "网络操作未授权"; return core.setProxyEnabled(false); }
            if ("game_on".equals(action)) { if (!Prefs.aiNetwork(host)) return "网络操作未授权"; return core.setGameMode(true); }
            if ("game_off".equals(action)) { if (!Prefs.aiNetwork(host)) return "网络操作未授权"; return core.setGameMode(false); }
            if ("list_nodes".equals(action)) {
                org.json.JSONArray ns = core.autoNodes();
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ns.length(); i++) {
                    org.json.JSONObject n = ns.optJSONObject(i);
                    if (n == null) continue;
                    if (sb.length() > 0) sb.append("；");
                    sb.append(n.optString("tag", "")).append(" ").append(n.optInt("delay", 0) > 0 ? n.optInt("delay", 0) + "ms" : "—");
                }
                return sb.length() == 0 ? "读不到节点列表" : sb.toString();
            }
            if (action != null && action.startsWith("set_speed:")) {
                if (!Prefs.aiNetwork(host)) return "网络操作未授权";
                return core.setSpeedNode(action.substring("set_speed:".length()).trim());
            }
            if (action != null && action.startsWith("set_proxy:")) {
                if (!Prefs.aiNetwork(host)) return "网络操作未授权";
                String tag = action.substring("set_proxy:".length()).trim();
                if ("Auto".equals(tag)) { core.setProxyNode("Auto"); return "Proxy 已切到 Auto"; }
                return core.setProxyNode(tag);
            }
            if (action != null && action.startsWith("add_game:")) {
                if (!Prefs.aiRules(host)) return "规则与列表操作未授权";
                return Extras.addGamePackage(host, action.substring("add_game:".length()).trim());
            }
            if (action != null && action.startsWith("remove_game:")) {
                if (!Prefs.aiRules(host)) return "规则与列表操作未授权";
                return Extras.removeGamePackage(host, action.substring("remove_game:".length()).trim());
            }
            if ("export_settings".equals(action)) {
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                return Extras.exportSettings(host);
            }
            if ("import_settings".equals(action)) {
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                return Extras.importSettings(host);
            }
            if ("dev_on".equals(action)) {
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                Extras.setDevMode(host, true);
                return "开发者模式已开启";
            }
            if ("dev_off".equals(action)) { Extras.setDevMode(host, false); return "开发者模式已关闭"; }
            if ("check_update".equals(action)) {
                if (!Prefs.aiAdvanced(host)) return "高级操作未授权";
                return Extras.checkUpdate(host);
            }
            if ("restart_service".equals(action)) {
                if (!Prefs.aiSelfRepair(host)) return "自修复未开启";
                return core.restartService();
            }
            if ("clear_pause".equals(action)) {
                if (!Prefs.aiSelfRepair(host)) return "自修复未开启";
                return core.clearProxyPause();
            }
            if ("self_repair".equals(action)) {
                if (!Prefs.aiSelfRepair(host)) return "自修复未开启";
                return core.selfRepair();
            }
            if ("optimize".equals(action)) {
                if (!Prefs.aiSelfRepair(host)) return "自修复未开启";
                return core.fullOptimize();
            }
            if ("config_repair".equals(action)) {
                if (!Prefs.aiSelfRepair(host)) return "自修复未开启";
                return core.repairConfig();
            }
            if ("auto_detect_on".equals(action)) { if (!Prefs.aiRules(host)) return "规则与列表操作未授权"; Prefs.setAutoDetect(host, true); return core.setAutoDetect(true); }
            if ("auto_detect_off".equals(action)) { if (!Prefs.aiRules(host)) return "规则与列表操作未授权"; Prefs.setAutoDetect(host, false); return core.setAutoDetect(false); }
            if ("auto_node_on".equals(action)) { if (!Prefs.aiRules(host)) return "规则与列表操作未授权"; Prefs.setAutoNode(host, true); return core.setAutoNode(true); }
            if ("auto_node_off".equals(action)) { if (!Prefs.aiRules(host)) return "规则与列表操作未授权"; Prefs.setAutoNode(host, false); return core.setAutoNode(false); }
            if ("rollback".equals(action)) {
                if (!Prefs.aiSelfRepair(host)) return "自修复未开启";
                return Extras.rollback(host);
            }
            if (action.startsWith("ping:")) return Ops.pingHost(action.substring(5).trim());
            if (action.startsWith("dns:")) return Ops.dnsLookup(action.substring(4).trim());
            if (action.startsWith("http_probe:")) return Ops.httpProbe(action.substring(11).trim());
            if ("rules_show".equals(action)) {
                String rt = Extras.rulesText(host);
                return rt == null || rt.trim().isEmpty() ? "条件规则为空" : rt.trim();
            }
            if ("expert_report".equals(action)) return Ops.expertReport(host, core);
            if ("network_info".equals(action)) return Ops.networkInfo(host);
            if ("export_diag".equals(action)) return Ops.exportDiagnosis(host);
            if ("diagnose".equals(action)) return Brain.diagnose(host, core);
            if ("drill".equals(action)) return Ops.drill(core);
            if ("probe".equals(action)) return Brain.probe(host, core);
            if ("score".equals(action)) return Brain.scoreReport(host);
            if ("copilot".equals(action)) return Brain.copilotReport(host);
            if ("privacy".equals(action)) return Ops.privacyCheck(host);
            if ("vpn".equals(action)) return Ops.vpnCheck(host);
            if ("profile".equals(action)) return Ops.nodeProfile(core);
            if ("connections".equals(action)) return Ops.connections(core);
            if ("logs".equals(action)) {
                String l = core.recentLogs();
                if (l.length() > 1200) l = l.substring(0, 1200) + "…";
                return l.isEmpty() ? "没有日志" : l;
            }
            if ("delays".equals(action)) return Extras.delayReport(host);
            if ("rules_on".equals(action)) {
                if (!Prefs.aiRules(host)) return "规则与列表操作未授权";
                String t = Extras.rulesText(host);
                String r = t.contains("enabled=") ? t.replace("enabled=0", "enabled=1") : ("enabled=1\n" + t);
                Extras.saveRules(host, r);
                return "条件规则已启用";
            }
            if ("rules_off".equals(action)) {
                if (!Prefs.aiRules(host)) return "规则与列表操作未授权";
                String t = Extras.rulesText(host);
                String r = t.contains("enabled=") ? t.replace("enabled=1", "enabled=0") : t;
                Extras.saveRules(host, r);
                return "条件规则已停用";
            }
            if ("export_games".equals(action)) { if (!Prefs.aiRules(host)) return "规则与列表操作未授权"; return Extras.exportGames(host); }
            if ("import_games".equals(action)) { if (!Prefs.aiRules(host)) return "规则与列表操作未授权"; return Extras.importGames(host); }
            if ("status".equals(action)) {
                NetProxyCore.State st = core.readState();
                return I18n.t(host, "服务=") + (st.serviceState.isEmpty() ? I18n.t(host, "未知") : st.serviceState)
                        + " " + I18n.t(host, "出口=") + (st.proxy.isEmpty() ? "—" : st.proxy)
                        + " " + I18n.t(host, "游戏=") + I18n.t(host, st.gameModeActive ? "开" : "关")
                        + " " + I18n.t(host, "暂停=") + I18n.t(host, st.paused ? "是" : "否");
            }
        } catch (Exception e) {
            return "操作失败：" + e.getMessage();
        }
        return "";
    }

    private void pickModelDialog(final EditText base, final EditText model, final EditText key) {
        final String baseUrl = base.getText().toString().trim();
        final String apiKey = key.getText().toString().trim();
        final LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        final TextView loading = new TextView(host);
        loading.setText(I18n.t(host, "正在获取模型列表…"));
        loading.setTextColor(col(R.color.muted));
        loading.setTextSize(12);
        box.addView(loading);
        final FeiyuDialog[] holder = new FeiyuDialog[0];
        final android.app.Dialog dlg = FeiyuDialog.withBody(host, "选择模型", null, box, "取消", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { }
        }, null, null, null);
        new Thread(new Runnable() {
            @Override public void run() {
                java.util.List<String> list = new java.util.ArrayList<String>();
                String err = "";
                try { list = AiManager.fetchModels(baseUrl, apiKey); }
                catch (Exception e) { err = e.getMessage(); }
                final java.util.List<String> models = list;
                final String error = err;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        box.removeAllViews();
                        if (models.isEmpty()) {
                            TextView tip = new TextView(host);
                            tip.setText(I18n.t(host, "没拿到列表") + (error.isEmpty() ? "" : "：" + error) + "\n" + I18n.t(host, "可先用下面的常用模型，或手动填上面的输入框"));
                            tip.setTextColor(col(R.color.muted));
                            tip.setTextSize(12);
                            box.addView(tip);
                            String[] preset = new String[] { "deepseek-chat", "deepseek-reasoner", "gpt-4o-mini", "gpt-4o" };
                            for (final String p : preset) {
                                TextView t = new TextView(host);
                                t.setText(p);
                                t.setTextColor(ThemeManager.accent(host));
                                t.setTextSize(14);
                                t.setPadding(0, dp(10), 0, dp(2));
                                t.setOnClickListener(new View.OnClickListener() {
                                    @Override public void onClick(View v) { model.setText(p); dlg.dismiss(); }
                                });
                                box.addView(t);
                            }
                        } else {
                            for (final String id : models) {
                                TextView t = new TextView(host);
                                t.setText(id);
                                t.setTextColor(col(R.color.text));
                                t.setTextSize(14);
                                t.setPadding(0, dp(10), 0, dp(2));
                                t.setOnClickListener(new View.OnClickListener() {
                                    @Override public void onClick(View v) { model.setText(id); dlg.dismiss(); }
                                });
                                box.addView(t);
                            }
                        }
                    }
                });
            }
        }).start();
    }

    private void showSettings() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, dp(8), pad, dp(4));

        EditText base = new EditText(host);
        base.setHint("API Base URL");
        base.setText(ai.getBaseUrl());
        base.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        base.setTextColor(col(R.color.text));
        base.setHintTextColor(col(R.color.muted));
        box.addView(label("接口地址（OpenAI 兼容）"));
        box.addView(base);

        EditText model = new EditText(host);
        model.setHint("model");
        model.setText(ai.getModel());
        model.setTextColor(col(R.color.text));
        model.setHintTextColor(col(R.color.muted));
        box.addView(label("模型"));
        box.addView(model);

        EditText key = new EditText(host);
        key.setHint("API Key");
        key.setText(ai.getApiKey());
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setTextColor(col(R.color.text));
        key.setHintTextColor(col(R.color.muted));
        box.addView(label("API Key（只存本机）"));
        box.addView(key);
        TextView pickModel = new TextView(host);
        pickModel.setText("▾ 选择模型（自动获取，也可手动改上面的输入框）");
        pickModel.setTextColor(ThemeManager.accent(host));
        pickModel.setTextSize(12);
        pickModel.setPadding(0, dp(6), 0, dp(2));
        pickModel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickModelDialog(base, model, key); }
        });
        box.addView(pickModel);


        CheckBox logs = new CheckBox(host);
        logs.setText("把运行日志摘要发给管家");
        logs.setTextColor(col(R.color.text));
        logs.setChecked(Prefs.aiLogs(host));
        box.addView(logs);
        CheckBox repair = new CheckBox(host);
        repair.setText("允许 AI 自修复（重启服务 / 清暂停）");
        repair.setTextColor(col(R.color.text));
        repair.setChecked(Prefs.aiSelfRepair(host));
        box.addView(repair);
        CheckBox netSwitch = new CheckBox(host);
        netSwitch.setText("允许 AI 开关代理与游戏模式、切节点");
        netSwitch.setTextColor(col(R.color.text));
        netSwitch.setChecked(Prefs.aiNetwork(host));
        box.addView(netSwitch);
        CheckBox rulesSwitch = new CheckBox(host);
        rulesSwitch.setText("允许 AI 改自动开关、条件规则与游戏列表");
        rulesSwitch.setTextColor(col(R.color.text));
        rulesSwitch.setChecked(Prefs.aiRules(host));
        box.addView(rulesSwitch);
        CheckBox advSwitch = new CheckBox(host);
        advSwitch.setText("允许 AI 高级操作（规则全文、直连应用、导入导出、开发者模式）");
        advSwitch.setTextColor(col(R.color.text));
        advSwitch.setChecked(Prefs.aiAdvanced(host));
        box.addView(advSwitch);

        ScrollView sv = new ScrollView(host);
        sv.addView(box);
        FeiyuDialog.withBody(host, "模型设置", null, sv, "保存", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface dialog, int which) {
                ai.save(base.getText().toString(), model.getText().toString(), key.getText().toString());
                refreshCharacter();
                host.refreshCharacter();
                Prefs.setAiLogs(host, logs.isChecked());
                Prefs.setAiSelfRepair(host, repair.isChecked());
                Prefs.setAiNetwork(host, netSwitch.isChecked());
                Prefs.setAiRules(host, rulesSwitch.isChecked());
                Prefs.setAiAdvanced(host, advSwitch.isChecked());
                refreshModelLabel();
                Toast.makeText(host, "已保存", Toast.LENGTH_SHORT).show();
            }
        }, "清空对话", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface dialog, int which) {
                history.length();
                try { while (history.length() > 0) history.remove(0); } catch (Exception ignored) {}
                saveHistory();
                chatList.removeAllViews();
                addBubble(I18n.t(host, "对话已清空。"), false);
            }
        }, "取消");
    }

    private TextView label(String text) {
        TextView tv = new TextView(host);
        tv.setText(text);
        tv.setTextColor(col(R.color.muted));
        tv.setTextSize(11);
        tv.setPadding(0, dp(8), 0, dp(2));
        return tv;
    }

}
