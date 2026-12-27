package com.feiyu.netproxy;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/** 5.x 实验功能：体验采样与评分、网络副驾、诊断、配置分享码。 */
final class Brain {
    private static final String NAME = "brain";
    private static final int MAX_SAMPLES = 300;

    private Brain() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    // ---------- 1. 体验采样 ----------
    static JSONArray samples(Context c) {
        try { return new JSONArray(p(c).getString("samples", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    static void addSample(Context c, String node, String app, int ms, boolean ok) {
        try {
            JSONArray arr = samples(c);
            JSONObject o = new JSONObject();
            o.put("t", System.currentTimeMillis());
            o.put("node", node == null ? "" : node);
            o.put("app", app == null ? "" : app);
            o.put("ms", ms);
            o.put("ok", ok);
            arr.put(o);
            while (arr.length() > MAX_SAMPLES) arr = dropFirst(arr);
            p(c).edit().putString("samples", arr.toString()).commit();
        } catch (Exception ignored) {}
    }

    private static JSONArray dropFirst(JSONArray a) throws Exception {
        JSONArray o = new JSONArray();
        for (int i = 1; i < a.length(); i++) o.put(a.optJSONObject(i));
        return o;
    }

    private static String foregroundApp() {
        try {
            String out = Extras.root("dumpsys activity activities 2>/dev/null | grep -m1 -E 'mResumedActivity|topResumedActivity'");
            if (out.isEmpty()) return "";
            int slash = out.indexOf('/');
            int space = out.lastIndexOf(' ', slash > 0 ? slash : out.length() - 1);
            if (slash < 0) return "";
            String seg = out.substring(0, slash).trim();
            int sp = seg.lastIndexOf(' ');
            if (sp >= 0) seg = seg.substring(sp + 1);
            return seg.trim();
        } catch (Exception e) { return ""; }
    }

    /** 实测一次：当前出口节点 + 一个 204 探测，记录耗时与成败。 */
    static String probe(Context c, NetProxyCore core) {
        String node = "";
        try {
            NetProxyCore.State st = core.readState();
            node = (st.speed != null && !st.speed.isEmpty()) ? st.speed : st.proxy;
            if (st.proxy != null && !"Auto".equals(st.proxy)) node = st.proxy;
        } catch (Exception ignored) {}
        String app = foregroundApp();
        long t0 = System.currentTimeMillis();
        boolean ok = false;
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL("https://www.gstatic.com/generate_204").openConnection();
            hc.setConnectTimeout(5000);
            hc.setReadTimeout(8000);
            int code = hc.getResponseCode();
            ok = code >= 200 && code < 400;
            hc.disconnect();
        } catch (Exception ignored) {}
        int ms = (int) (System.currentTimeMillis() - t0);
        addSample(c, node, app, ms, ok);
        return (ok ? "探测成功" : "探测失败") + " · " + ms + "ms · 节点 " + (node.isEmpty() ? "未知" : node)
                + (app.isEmpty() ? "" : " · 前台 " + app);
    }

    /** 刷新时顺手采样，5 分钟最多一次。 */
    static void autoSample(Context c, NetProxyCore core) {
        try {
            long last = p(c).getLong("lastAuto", 0);
            if (System.currentTimeMillis() - last < 5 * 60 * 1000) return;
            p(c).edit().putLong("lastAuto", System.currentTimeMillis()).commit();
            probe(c, core);
        } catch (Exception ignored) {}
    }

    // ---------- 2. 评分与周报 ----------
    static class NodeStat {
        String node = "";
        int ok = 0;
        int fail = 0;
        long sum = 0;
        int best = Integer.MAX_VALUE;
        int last = 0;
        int score = 0;
    }

    private static List<NodeStat> stats(Context c, long since) {
        Map<String, NodeStat> m = new HashMap<String, NodeStat>();
        JSONArray arr = samples(c);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optLong("t", 0) < since) continue;
            String n = o.optString("node", "");
            if (n.isEmpty()) n = "未知节点";
            NodeStat s = m.get(n);
            if (s == null) { s = new NodeStat(); s.node = n; m.put(n, s); }
            int ms = o.optInt("ms", 0);
            s.last = ms;
            if (o.optBoolean("ok", false)) {
                s.ok++;
                s.sum += ms;
                if (ms < s.best) s.best = ms;
            } else s.fail++;
        }
        List<NodeStat> list = new ArrayList<NodeStat>(m.values());
        for (NodeStat s : list) {
            int total = s.ok + s.fail;
            double okRate = total == 0 ? 0 : (s.ok * 100.0 / total);
            double avg = s.ok == 0 ? 1000 : (s.sum * 1.0 / s.ok);
            int score = (int) Math.round(okRate - Math.min(60, avg / 25.0));
            s.score = Math.max(0, Math.min(100, score));
        }
        java.util.Collections.sort(list, new java.util.Comparator<NodeStat>() {
            @Override public int compare(NodeStat a, NodeStat b) { return b.score - a.score; }
        });
        return list;
    }

    static String scoreReport(Context c) {
        long week = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        List<NodeStat> weekList = stats(c, week);
        List<NodeStat> all = stats(c, 0);
        if (all.isEmpty()) return "还没有体验样本。点「测一次」或正常使用后会慢慢积累。";
        StringBuilder sb = new StringBuilder();
        sb.append("近 7 天节点体验分\n");
        if (weekList.isEmpty()) sb.append("（近 7 天还没有样本）\n");
        for (int i = 0; i < Math.min(8, weekList.size()); i++) {
            NodeStat s = weekList.get(i);
            int total = s.ok + s.fail;
            sb.append(i + 1).append(". ").append(s.node).append(" · ").append(s.score).append(" 分")
                    .append(" · 成功 ").append(s.ok).append("/").append(total)
                    .append(" · 平均 ").append(s.ok == 0 ? "—" : (s.sum / s.ok) + "ms").append("\n");
        }
        sb.append("\n本周小结：共 ").append(samples(c).length()).append(" 条样本；");
        NodeStat best = weekList.isEmpty() ? null : weekList.get(0);
        if (best != null) sb.append("体验最好的是 ").append(best.node).append("（").append(best.score).append(" 分）。");
        else sb.append("样本还不够下结论。");
        return sb.toString().trim();
    }

    // ---------- 3. 网络副驾 ----------
    static String copilotReport(Context c) {
        long week = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        JSONArray arr = samples(c);
        Map<String, int[]> appNode = new HashMap<String, int[]>(); // key app|node -> [ok, fail, sum, n]
        Map<String, int[]> nodeFail = new HashMap<String, int[]>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null || o.optLong("t", 0) < week) continue;
            String app = o.optString("app", "");
            String node = o.optString("node", "");
            boolean ok = o.optBoolean("ok", false);
            int ms = o.optInt("ms", 0);
            if (!app.isEmpty() && !node.isEmpty()) {
                String k = app + "|" + node;
                int[] v = appNode.get(k);
                if (v == null) { v = new int[4]; appNode.put(k, v); }
                if (ok) { v[0]++; v[2] += ms; } else v[1]++;
            }
            if (!node.isEmpty()) {
                int[] v = nodeFail.get(node);
                if (v == null) { v = new int[2]; nodeFail.put(node, v); }
                if (ok) v[0]++; else v[1]++;
            }
        }
        StringBuilder sb = new StringBuilder();
        int sug = 0;
        // 建议 1：某应用在某节点失败多，换节点
        for (Map.Entry<String, int[]> e : appNode.entrySet()) {
            int[] v = e.getValue();
            int total = v[0] + v[1];
            if (total >= 3 && v[1] * 2 >= total) {
                String[] parts = e.getKey().split("\\|");
                sb.append("建议：").append(parts[0]).append(" 走 ").append(parts[1])
                        .append(" 失败 ").append(v[1]).append("/").append(total).append("，换一个节点试试\n");
                sug++;
            }
        }
        // 建议 2：整体最差节点避开
        for (Map.Entry<String, int[]> e : nodeFail.entrySet()) {
            int[] v = e.getValue();
            int total = v[0] + v[1];
            if (total >= 4 && v[1] * 2 >= total)
                sb.append("建议：").append(e.getKey()).append(" 失败率偏高（").append(v[1]).append("/").append(total).append("），让它降温\n");
        }
        // 建议 3：按小时看最佳节点
        List<NodeStat> list = stats(c, week);
        if (!list.isEmpty()) {
            NodeStat top = list.get(0);
            sb.append("建议：优先用 ").append(top.node).append("（体验分 ").append(top.score).append("）\n");
            p(c).edit().putString("copilotTop", top.node).commit();
        }
        if (sb.length() == 0) return "样本还不够，先点「测一次」或者正常用一阵，副驾才有话可说。";
        sb.append("\n点「采纳建议」会把 Speed 切到上面推荐节点。");
        return sb.toString().trim();
    }

    static String adoptCopilot(Context c, NetProxyCore core) {
        String top = p(c).getString("copilotTop", "");
        if (top.isEmpty()) return "还没有推荐节点，先看一次副驾建议";
        try {
            String r = core.setSpeedNode(top);
            return "已把 Speed 切到 " + top + "：" + r;
        } catch (Exception e) {
            return "切换失败：" + e.getMessage();
        }
    }

    // ---------- 4. 事件驱动自动化：配置说明 ----------
    static String eventsHint() {
        return "支持键：\n"
                + "wifi / cell：网络类型动作\n"
                + "night_start / night_end / night：夜间时段\n"
                + "lowbatt / lowbatt_action：电量阈值\n"
                + "wifi_ssid / wifi_ssid_action：连上某 WiFi\n"
                + "app / app_action：打开某应用\n"
                + "dnsfail / dnsfail_action：DNS 失败次数达到阈值\n"
                + "dryrun=1：只记日志不动手\n"
                + "动作为 proxy_on / proxy_off / game_on / game_off";
    }

    // ---------- 5. 诊断（给 AI 管家也用） ----------
    static String diagnose(Context c, NetProxyCore core) {
        StringBuilder sb = new StringBuilder();
        NetProxyCore.State s = core.readState();
        sb.append("服务=").append(s.serviceState.isEmpty() ? "未知" : s.serviceState);
        sb.append("；出口=").append(s.proxy.isEmpty() ? "未知" : s.proxy);
        sb.append("；Auto=").append(s.auto.isEmpty() ? "未知" : s.auto);
        sb.append("；Speed=").append(s.speed.isEmpty() ? "未知" : s.speed);
        sb.append("；暂停=").append(s.paused ? "是" : "否");
        sb.append("；游戏模式=").append(s.gameModeActive ? "开" : "关").append("\n");
        List<String> issues = new ArrayList<String>();
        if (!s.rootOk) issues.add("root 不可用或未授权");
        if ("ready".equals(s.serviceState)) {
        } else if (s.paused) issues.add("代理处于暂停状态（先清暂停再启动）");
        else if (!s.serviceState.isEmpty()) issues.add("服务不在 ready 状态（" + s.serviceState + "）");
        if (!s.logging) issues.add("运行日志已被关闭（排查问题时可先打开）");
        if (s.auto.isEmpty()) issues.add("Auto 组未知（NetProxy 可能未加载完）");
        String sv = Extras.scriptVersion(c);
        if (sv.isEmpty()) issues.add("后台脚本版本未知（点一次安装 / 更新后台组件）");
        String log = "";
        try { log = core.recentLogs(); } catch (Exception ignored) {}
        int err = 0;
        for (String line : log.split("\n")) {
            String l = line.toLowerCase(Locale.US);
            if (l.contains("error") || l.contains("fail") || l.contains("失败") || l.contains("timeout")) err++;
        }
        if (err > 3) issues.add("最近日志里失败/错误行较多（" + err + " 条）");
        if (issues.isEmpty()) sb.append("没看到明显问题。");
        else {
            sb.append("发现：");
            for (int i = 0; i < issues.size(); i++) sb.append(i + 1).append(". ").append(issues.get(i)).append("；");
            sb.append("\n建议一步：" ).append(issues.contains("代理处于暂停状态（先清暂停再启动）")
                    ? "清暂停并重启 NetProxy（自修复）"
                    : (s.rootOk && !"ready".equals(s.serviceState) ? "重启 NetProxy 服务" : "看最近日志定位"));
        }
        return sb.toString().trim();
    }

    // ---------- 6. 配置分享码 ----------

    /** 本地指令栏：不依赖 AI Key，直接用关键词执行常用动作。 */
    static String command(Context c, String raw, NetProxyCore core) {
        String t = raw == null ? "" : raw.trim();
        if (t.isEmpty()) return "说点什么：开代理、关代理、游戏模式开、切到香港、诊断、体检、测速、节点画像、回滚、最优";
        String s = t.toLowerCase(Locale.US);
        try {
            if (s.contains("最优") || s.contains("优化")) return core.fullOptimize();
            if (s.contains("自修复") || s.contains("修复")) return core.selfRepair();
            if (s.contains("回滚")) return Extras.rollback(c);
            if (s.contains("隐私")) return Ops.privacyCheck(c);
            if (s.contains("vpn") || s.contains("通道")) return Ops.vpnCheck(c);
            if (s.contains("节点画像") || s.equals("节点")) return Ops.nodeProfile(core);
            if (s.contains("连接") || s.contains("流量")) return Ops.connections(core);
            if (s.contains("体检") || s.contains("演习")) return Ops.drill(core);
            if (s.contains("诊断") || s.contains("怎么卡")) return diagnose(c, core);
            if (s.contains("测速") || s.contains("测一次")) return probe(c, core);
            if (s.contains("周报") || s.contains("评分")) return scoreReport(c);
            if (s.contains("副驾") || s.contains("建议")) return copilotReport(c);
            if (s.endsWith("日志")) return core.recentLogs().isEmpty() ? "没有日志" : core.recentLogs();
            if (s.contains("状态")) {
                NetProxyCore.State st = core.readState();
                return "服务=" + (st.serviceState.isEmpty() ? "未知" : st.serviceState) + " · 出口=" + (st.proxy.isEmpty() ? "未知" : st.proxy)
                        + " · Auto=" + (st.auto.isEmpty() ? "未知" : st.auto) + " · Speed=" + (st.speed.isEmpty() ? "未知" : st.speed)
                        + " · 暂停=" + (st.paused ? "是" : "否") + " · 游戏=" + (st.gameModeActive ? "开" : "关");
            }
            // 切节点：切到 / 切 / 换到 + 名字
            String node = "";
            for (String pre : new String[] { "切到", "切换到", "换到", "切", "换" }) {
                int i = t.indexOf(pre);
                if (i >= 0) { node = t.substring(i + pre.length()).trim(); break; }
            }
            if (!node.isEmpty()) {
                JSONArray nodes = core.autoNodes();
                String match = "";
                for (int i = 0; i < nodes.length(); i++) {
                    JSONObject o = nodes.optJSONObject(i);
                    if (o == null) continue;
                    String tag = o.optString("tag", "");
                    if (tag.equalsIgnoreCase(node) || tag.contains(node)) { match = tag; break; }
                }
                if (match.isEmpty()) return "没找到节点：" + node;
                String r = core.setSpeedNode(match);
                try { core.setProxyNode("Auto"); } catch (Exception ignored) {}
                return r;
            }
            if (s.contains("关代理") || s.equals("关")) return core.setProxyEnabled(false);
            if (s.contains("开代理") || s.equals("开")) return core.setProxyEnabled(true);
            if (s.contains("游戏") && (s.contains("关") || s.contains("停"))) return core.setGameMode(false);
            if (s.contains("游戏")) return core.setGameMode(true);
            return "没听懂。可以试：开代理 / 关代理 / 游戏模式开 / 切到香港 / 诊断 / 测速 / 节点画像 / 回滚 / 最优";
        } catch (Exception e) {
            return "执行失败：" + e.getMessage();
        }
    }

    private static String sha(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) sb.append(String.format("%02x", d[i]));
            return sb.toString();
        } catch (Exception e) { return "00000000"; }
    }

    static String exportCode(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("v", 1);
            o.put("rules", Extras.rulesText(c));
            o.put("schedules", Extras.schedules(c));
            o.put("memory", Extras.aiMemory(c));
            o.put("games", Extras.root("cat /data/adb/game-mode-games.txt 2>/dev/null"));
            String json = o.toString();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DeflaterOutputStream dos = new DeflaterOutputStream(bos);
            dos.write(json.getBytes("UTF-8"));
            dos.close();
            String b64 = android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING);
            return "FY1." + b64 + "." + sha(json);
        } catch (Exception e) {
            return "生成失败：" + e.getMessage();
        }
    }

    static String importCode(Context c, String code) {
        try {
            String t = code == null ? "" : code.trim();
            if (!t.startsWith("FY1.")) return "不是鲸鱼代理分享码（应以 FY1. 开头）";
            String[] parts = t.split("\\.");
            if (parts.length < 3) return "分享码格式不对";
            String b64 = parts[1];
            String sum = parts[2];
            byte[] raw = android.util.Base64.decode(b64, android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING);
            InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(raw));
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            String json = bos.toString("UTF-8");
            if (!sha(json).equals(sum)) return "校验失败：分享码可能被截断或改坏";
            JSONObject o = new JSONObject(json);
            if (o.has("rules")) Extras.saveRules(c, o.optString("rules"));
            if (o.has("schedules")) Extras.setSchedules(c, o.optString("schedules"));
            if (o.has("memory")) Extras.setAiMemory(c, o.optString("memory"));
            String games = o.optString("games", "");
            if (!games.isEmpty()) Extras.root("printf '%s' " + q(games) + " > /data/adb/game-mode-games.txt");
            return "已导入：规则" + (o.has("rules") ? "①" : "-") + "、定时" + (o.has("schedules") ? "①" : "-")
                    + "、AI 记忆" + (o.has("memory") ? "①" : "-") + "、游戏列表" + (games.isEmpty() ? "-" : "①");
        } catch (Exception e) {
            return "导入失败：" + e.getMessage();
        }
    }

    private static String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }
}
