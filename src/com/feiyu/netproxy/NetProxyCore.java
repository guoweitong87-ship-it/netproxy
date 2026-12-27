package com.feiyu.netproxy;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Native control plane for NetProxy: status and policy actions go straight to the local APIs. */
public final class NetProxyCore {
    private static final String DEFAULT_apiBase = "http://127.0.0.1:9090/api/v1";
    private static final String DEFAULT_clashBase = "http://127.0.0.1:9092";
    private String apiBase = DEFAULT_apiBase;
    private String clashBase = DEFAULT_clashBase;
    private String apiKey = "";
    private String clashKey = "";
    private boolean keysLoaded = false;

    public static final class State {
        public String serviceState = "";
        public String proxy = "";
        public String auto = "";
        public String speed = "";
        public boolean paused = false;
        public boolean gameAuto = false;
        public boolean gameModeActive = false;
        public boolean autoDetect = true;
        public boolean autoNode = true;
        public boolean logging = true;
        public boolean rootOk = false;
        public String error = "";
    }

    private String root(String cmd) {
        Process p = null;
        try {
            String su = new java.io.File("/data/adb/ksu/bin/su").exists() ? "/data/adb/ksu/bin/su" : "su";
            p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        } finally {
            if (p != null) try { p.destroy(); } catch (Exception ignored) {}
        }
    }

    private void logAction(String msg) {
        try {
            String cmd = "L=/data/adb/netproxy-app.log; "
                    + "[ -f \"$L\" ] && [ \"$(wc -c < \"$L\" 2>/dev/null || echo 0)\" -gt 262144 ] && tail -n 800 \"$L\" > \"$L.tmp\" && mv \"$L.tmp\" \"$L\"; "
                    + "printf '%s %s\\n' \"$(date '+%F %T')\" " + q(msg) + " >> \"$L\"";
            root(cmd);
        } catch (Exception ignored) {}
    }

    private String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private static int portFrom(String listen, int fallback) {
        try {
            if (listen != null) {
                int i = listen.lastIndexOf(':');
                if (i >= 0) {
                    int p = Integer.parseInt(listen.substring(i + 1).trim());
                    if (p > 0) return p;
                }
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    private void loadKeys() throws Exception {
        if (keysLoaded) return;
        String net = root("cat /data/adb/netproxy/config/netproxy.json 2>/dev/null");
        if (net.isEmpty()) throw new Exception("读不到 NetProxy 配置");
        JSONObject nj = new JSONObject(net);
        JSONObject api = nj.optJSONObject("api");
        if (api == null) throw new Exception("NetProxy 配置里没有 api 段");
        apiKey = api.optString("secret", "");
        if (apiKey.isEmpty()) throw new Exception("NetProxy 配置里没有 API 密钥");
        apiBase = "http://127.0.0.1:" + portFrom(api.optString("listen", ""), api.optInt("port", 9090)) + "/api/v1";
        String sb = root("cat /data/adb/netproxy/config/singbox/config.json 2>/dev/null");
        if (!sb.isEmpty()) {
            try {
                JSONObject sj = new JSONObject(sb);
                JSONObject exp = sj.optJSONObject("experimental");
                JSONObject ca = exp != null ? exp.optJSONObject("clash_api") : null;
                if (ca != null) {
                    clashKey = ca.optString("secret", "");
                    clashBase = "http://127.0.0.1:" + portFrom(ca.optString("listen", ""), 9092);
                } else {
                    String ep = sj.optString("external_controller", "");
                    if (!ep.isEmpty()) {
                        if (!ep.startsWith("http")) ep = "http://" + ep;
                        clashBase = ep;
                    }
                }
            } catch (Exception ignored) { clashKey = ""; }
        }
        keysLoaded = true;
    }

    private JSONObject http(String url, String method, String token, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setRequestMethod(method);
        if (!token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            byte[] raw = body.toString().getBytes(StandardCharsets.UTF_8);
            OutputStream os = c.getOutputStream();
            os.write(raw);
            os.close();
        }
        int code = c.getResponseCode();
        StringBuilder sb = new StringBuilder();
        java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (in != null) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
        }
        c.disconnect();
        JSONObject j = new JSONObject(sb.toString());
        if (!j.optBoolean("ok", false)) {
            throw new Exception(j.optString("message", "HTTP " + code));
        }
        return j;
    }

    private JSONObject groups() throws Exception {
        loadKeys();
        JSONObject r = http(apiBase + "/policy-groups", "GET", apiKey, null);
        return r.getJSONObject("data");
    }

    private String selected(JSONObject data, String tag) {
        JSONArray gs = data.optJSONArray("groups");
        if (gs == null) return "";
        for (int i = 0; i < gs.length(); i++) {
            JSONObject g = gs.optJSONObject(i);
            if (g != null && tag.equals(g.optString("tag"))) return g.optString("selected", "");
        }
        return "";
    }

    private void selectPolicy(String group, String member) throws Exception {
        loadKeys();
        JSONObject svc = http(apiBase + "/service", "GET", apiKey, null);
        long started = svc.getJSONObject("data").optLong("core_started_at_millis", 0);
        JSONObject body = new JSONObject();
        body.put("group_tag", group);
        body.put("member_tag", member);
        body.put("core_started_at_millis", started);
        http(apiBase + "/policy-groups/select", "POST", apiKey, body);
    }

    private void selectProxy(String member) throws Exception {
        selectPolicy("Proxy", member);
    }

    /** 最近延迟历史里「连续变慢」的节点：给它加降温惩罚，选节点时尽量避开。 */
    private java.util.Set<String> coolingNodes() {
        java.util.Set<String> cool = new java.util.HashSet<String>();
        try {
            String raw = root("tail -n 60 /data/adb/netproxy-delay-hist 2>/dev/null");
            if (raw.isEmpty()) return cool;
            java.util.Map<String, java.util.List<Integer>> hist = new java.util.HashMap<String, java.util.List<Integer>>();
            for (String line : raw.split("\\n")) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length != 2) continue;
                try {
                    int v = Integer.parseInt(parts[1]);
                    java.util.List<Integer> l = hist.get(parts[0]);
                    if (l == null) { l = new java.util.ArrayList<Integer>(); hist.put(parts[0], l); }
                    l.add(v);
                } catch (Exception ignored) {}
            }
            for (java.util.Map.Entry<String, java.util.List<Integer>> e : hist.entrySet()) {
                java.util.List<Integer> l = e.getValue();
                if (l.size() < 2) continue;
                int last = l.get(l.size() - 1);
                int prev = l.get(l.size() - 2);
                if (prev > 0 && last >= prev * 3 / 2) cool.add(e.getKey());
            }
        } catch (Exception ignored) {}
        return cool;
    }

    private String fastestNode(JSONObject data, String groupTag) {
        JSONArray gs = data.optJSONArray("groups");
        if (gs == null) return "";
        java.util.Set<String> cool = coolingNodes();
        for (int i = 0; i < gs.length(); i++) {
            JSONObject g = gs.optJSONObject(i);
            if (g == null || !groupTag.equals(g.optString("tag"))) continue;
            JSONArray items = g.optJSONArray("items");
            if (items == null) return "";
            String best = "";
            String bestCool = "";
            int bestDelay = Integer.MAX_VALUE;
            int bestCoolDelay = Integer.MAX_VALUE;
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                if (it == null || !"vless".equals(it.optString("type"))) continue;
                int delay = it.optInt("url_test_delay", 0);
                if (delay <= 0) continue;
                String tag = it.optString("tag", "");
                if (cool.contains(tag)) {
                    if (delay < bestCoolDelay) { bestCoolDelay = delay; bestCool = tag; }
                } else if (delay < bestDelay) {
                    bestDelay = delay;
                    best = tag;
                }
            }
            if (!best.isEmpty()) return best;
            return bestCool;
        }
        return "";
    }

    private void waitReady() throws Exception {
        for (int i = 0; i < 15; i++) {
            try {
                JSONObject svc = http(apiBase + "/service", "GET", apiKey, null);
                if ("ready".equals(svc.getJSONObject("data").optString("state", ""))) return;
            } catch (Exception ignored) {}
            try { Thread.sleep(1000); } catch (InterruptedException ignored) { return; }
        }
        throw new Exception("NetProxy 还未就绪");
    }

    public String optimizeAll() throws Exception {
        String tx = Ops.txSnapshot("optimize");
        clearProxyPause();
        loadKeys();
        JSONObject svc = http(apiBase + "/service", "GET", apiKey, null);
        String st = svc.getJSONObject("data").optString("state", "");
        if (!"ready".equals(st)) {
            try { http(apiBase + "/service/start", "POST", apiKey, new JSONObject()); }
            catch (Exception ignored) {}
            waitReady();
        }
        JSONObject gd = groups();
        String best = fastestNode(gd, "Auto");
        selectPolicy("Proxy", "Auto");
        if (!best.isEmpty()) {
            try { selectPolicy("Speed", best); }
            catch (Exception e) { return "已切 Proxy=Auto；Speed 切换失败：" + e.getMessage(); }
        }
        root("rm -f /data/adb/game-auto.state /data/adb/game-mode.prev /data/adb/game-auto.paused");
        root("echo off > /data/adb/game-mode-status");
        root("if [ -f /data/adb/start-extras.sh ]; then sh /data/adb/start-extras.sh >/dev/null 2>&1; fi");
        return "已应用最优配置：Proxy=Auto，Speed=" + (best.isEmpty() ? "保持不变" : best) + "，游戏锁定已清除" + (tx.isEmpty() ? "" : "（事务快照 " + tx + "）");
    }

    public State readState() {
        State st = new State();
        try {
            loadKeys();
            JSONObject svc = http(apiBase + "/service", "GET", apiKey, null);
            st.serviceState = svc.getJSONObject("data").optString("state", "");
            JSONObject gd = groups();
            st.proxy = selected(gd, "Proxy");
            st.auto = selected(gd, "Auto");
            st.speed = selected(gd, "Speed");
        } catch (Exception e) {
            st.error = e.getMessage();
        }
        String r1 = root("test -f /data/adb/game-auto.state && echo 1 || echo 0");
        st.rootOk = "0".equals(r1) || "1".equals(r1);
        if (st.rootOk) {
            st.gameAuto = "1".equals(r1);
            st.gameModeActive = "on".equals(root("cat /data/adb/game-mode-status 2>/dev/null"));
            st.autoDetect = !"off".equals(root("cat /data/adb/game-auto.auto-detect 2>/dev/null").trim());
            st.autoNode = !"off".equals(root("cat /data/adb/game-auto.auto-node 2>/dev/null").trim());
            st.logging = !"off".equals(root("cat /data/adb/netproxy.logging 2>/dev/null").trim());
            String p1 = root("test -f /data/adb/proxy-paused && echo 1 || echo 0");
            String p2 = root("test -f /sdcard/Download/FeiyuNetProxy/proxy-paused && echo 1 || echo 0");
            String p3 = root("test -f /sdcard/Download/DSH-Go/proxy-paused && echo 1 || echo 0");
            st.paused = "1".equals(p1) || "1".equals(p2) || "1".equals(p3);
        }
        return st;
    }

    /** 读 Auto 组里各节点的最近测速延迟，供延迟历史记录。 */
    /** 读取本机 NetProxy 内核版本（API 字段 → clash /version → root 探测二进制）。 */
    public String kernelVersion() {
        try {
            loadKeys();
            JSONObject svc = http(apiBase + "/service", "GET", apiKey, null);
            JSONObject d = svc.optJSONObject("data");
            if (d != null) {
                String[] keys = new String[] { "kernel_version", "singbox_version", "core_version", "version" };
                for (String k : keys) {
                    String v = d.optString(k, "").trim();
                    if (!v.isEmpty()) return normKernel(v);
                }
            }
        } catch (Exception ignored) {}
        try {
            loadKeys();
            JSONObject v = getRaw(clashBase + "/version", clashKey);
            String ver = v.optString("version", "").trim();
            if (!ver.isEmpty()) {
                String meta = v.optString("meta", "").trim();
                return normKernel(meta.isEmpty() ? ver : (ver + " " + meta));
            }
        } catch (Exception ignored) {}
        try {
            String out = root("for b in /data/adb/netproxy/sing-box /data/adb/netproxy/bin/sing-box /data/adb/netproxy/core/sing-box /data/adb/netproxy/binaries/sing-box; do [ -x \"$b\" ] && \"$b\" version 2>/dev/null | head -2 && break; done; which sing-box 2>/dev/null");
            for (String line : out.split("\n")) {
                String t = line.trim();
                if (t.isEmpty()) continue;
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("(\\d+\\.\\d+(?:\\.\\d+)?(?:-[A-Za-z0-9.\\-]+)?)").matcher(t);
                if (m.find()) {
                    String ver = m.group(1);
                    return t.toLowerCase().contains("mihomo") ? ("mihomo " + ver) : ver;
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    private static String normKernel(String v) {
        if (v == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d+\\.\\d+(?:\\.\\d+)?(?:-[A-Za-z0-9.\\-]+)?)").matcher(v);
        String out = m.find() ? m.group(1) : v.trim();
        return v.toLowerCase().contains("mihomo") ? ("mihomo " + out) : out;
    }

    private JSONObject getRaw(String url, String token) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(9000);
        c.setRequestMethod("GET");
        if (token != null && !token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
        int code = c.getResponseCode();
        StringBuilder sb = new StringBuilder();
        java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (in != null) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
        }
        c.disconnect();
        if (code >= 400) throw new Exception("HTTP " + code);
        return new JSONObject(sb.toString());
    }

    /** /api/v1/service 的 data 段（含 state、pid 等）。 */
    public JSONObject serviceData() {
        try {
            loadKeys();
            JSONObject r = http(apiBase + "/service", "GET", apiKey, null);
            return r.optJSONObject("data");
        } catch (Exception e) { return null; }
    }

    /** Clash API 的连接列表（给流量看板用）。 */
    public JSONObject clashConnections() {
        try {
            loadKeys();
            return getRaw(clashBase + "/connections", clashKey);
        } catch (Exception e) {
            return null;
        }
    }

    /** Auto 组的节点列表（tag + 最近测速延迟），供节点面板使用。 */
    public JSONArray autoNodes() {
        JSONArray out = new JSONArray();
        try {
            loadKeys();
            JSONObject gd = groups();
            JSONArray gs = gd.optJSONArray("groups");
            if (gs == null) return out;
            for (int i = 0; i < gs.length(); i++) {
                JSONObject g = gs.optJSONObject(i);
                if (g == null || !"Auto".equals(g.optString("tag"))) continue;
                JSONArray items = g.optJSONArray("items");
                if (items == null) break;
                for (int j = 0; j < items.length(); j++) {
                    JSONObject it = items.optJSONObject(j);
                    if (it == null || !"vless".equals(it.optString("type"))) continue;
                    JSONObject o = new JSONObject();
                    o.put("tag", it.optString("tag", ""));
                    o.put("delay", it.optInt("url_test_delay", 0));
                    out.put(o);
                }
                break;
            }
        } catch (Exception ignored) {}
        return out;
    }

    /** 把 Speed 组切到指定节点。 */
    public String setSpeedNode(String tag) throws Exception {
        loadKeys();
        selectPolicy("Speed", tag);
        return "Speed 已切到 " + tag;
    }

    /** 把 Proxy 组切到指定节点。 */
    public String setProxyNode(String tag) throws Exception {
        loadKeys();
        selectPolicy("Proxy", tag);
        return "Proxy 已切到 " + tag;
    }

    /** 当前 Proxy / Auto / Speed 的选择，格式 "proxy|auto|speed"。 */
    public String currentSelection() {
        try {
            loadKeys();
            JSONObject gd = groups();
            return selected(gd, "Proxy") + "|" + selected(gd, "Auto") + "|" + selected(gd, "Speed");
        } catch (Exception e) {
            return "";
        }
    }

    public JSONObject delays() {
        JSONObject out = new JSONObject();
        try {
            loadKeys();
            JSONObject gd = groups();
            JSONArray gs = gd.optJSONArray("groups");
            if (gs == null) return out;
            for (int i = 0; i < gs.length(); i++) {
                JSONObject g = gs.optJSONObject(i);
                if (g == null || !"Auto".equals(g.optString("tag"))) continue;
                JSONArray items = g.optJSONArray("items");
                if (items == null) continue;
                for (int j = 0; j < items.length(); j++) {
                    JSONObject it = items.optJSONObject(j);
                    if (it == null) continue;
                    int d = it.optInt("url_test_delay", 0);
                    if (d > 0) out.put(it.optString("tag", ""), d);
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    public String setAutoDetect(boolean on) {
        root("mkdir -p /data/adb 2>/dev/null; echo " + (on ? "on" : "off") + " > /data/adb/game-auto.auto-detect");
        return on ? "自动识别：开" : "自动识别：关（只认列表）";
    }

    public boolean loggingEnabled() {
        return !"off".equals(root("cat /data/adb/netproxy.logging 2>/dev/null").trim());
    }

    public String setLogging(boolean on) {
        root("mkdir -p /data/adb 2>/dev/null; echo " + (on ? "on" : "off") + " > /data/adb/netproxy.logging");
        return on ? "运行日志：开" : "运行日志：关";
    }

    public String setAutoNode(boolean on) {
        root("mkdir -p /data/adb 2>/dev/null; echo " + (on ? "on" : "off") + " > /data/adb/game-auto.auto-node");
        return on ? "自动选节点：开" : "自动选节点：关";
    }

    public String setProxyEnabled(boolean on) throws Exception {
        loadKeys();
        if (on) {
            http(apiBase + "/service/start", "POST", apiKey, new JSONObject());
            root("rm -f /data/adb/proxy-paused /sdcard/Download/FeiyuNetProxy/proxy-paused /sdcard/Download/DSH-Go/proxy-paused");
            return "代理已开启";
        }
        root("touch /data/adb/proxy-paused; mkdir -p /sdcard/Download/FeiyuNetProxy 2>/dev/null; touch /sdcard/Download/FeiyuNetProxy/proxy-paused");
        try {
            http(apiBase + "/service/stop", "POST", apiKey, new JSONObject());
        } catch (Exception e) {
            root("rm -f /data/adb/proxy-paused /sdcard/Download/FeiyuNetProxy/proxy-paused /sdcard/Download/DSH-Go/proxy-paused");
            throw e;
        }
        return "代理已关闭";
    }

    public String recentLogs() {
        String game = root("tail -n 30 /data/adb/game-auto.log 2>/dev/null");
        String guard = root("tail -n 30 /data/adb/netproxy-guard.log 2>/dev/null");
        String s = "【game-auto】\n" + game + "\n【netproxy-guard】\n" + guard;
        if (s.length() > 3500) s = s.substring(s.length() - 3500);
        return s.trim();
    }

    public String restartService() throws Exception {
        loadKeys();
        http(apiBase + "/service/restart", "POST", apiKey, new JSONObject());
        return "已重启 NetProxy 服务";
    }

    public String clearProxyPause() {
        root("rm -f /data/adb/proxy-paused /sdcard/Download/FeiyuNetProxy/proxy-paused /sdcard/Download/DSH-Go/proxy-paused");
        return "已清除代理暂停标志";
    }

    public String selfRepair() throws Exception {
        long t0 = System.currentTimeMillis();
        clearProxyPause();
        loadKeys();
        http(apiBase + "/service/restart", "POST", apiKey, new JSONObject());
        root("rm -f /data/adb/game-auto.paused");
        root("if [ -f /data/adb/start-extras.sh ]; then sh /data/adb/start-extras.sh >/dev/null 2>&1; fi");
        String r = "已清除暂停、重启 NetProxy 并拉起守护";
        logAction("一键自修复：" + r + "（耗时 " + (System.currentTimeMillis() - t0) + "ms）");
        return r;
    }

    private boolean writeRootFile(String path, String content) {
        try {
            String b64 = Base64.encodeToString(content.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
            String out = root("cp -p '" + path + "' '" + path + ".bak' 2>/dev/null; umask 077; printf '%s' '" + b64 + "' | base64 -d > '" + path + ".tmp' && mv '" + path + ".tmp' '" + path + "' && echo WRITE_OK");
            return out.contains("WRITE_OK");
        } catch (Exception e) {
            return false;
        }
    }

    /** Safe configuration maintenance: auto_start, Auto block/fake-node guards, then runtime repair. */
    public String fullOptimize() {
        long t0 = System.currentTimeMillis();
        String cfg;
        String run;
        try { cfg = repairConfig(); }
        catch (Exception e) { cfg = "配置修复失败：" + e.getMessage(); }
        try { run = optimizeAll(); }
        catch (Exception e) { run = "最优配置失败：" + e.getMessage(); }
        String res = "全面优化：\n" + cfg + "\n" + run;
        logAction("一键最优配置：" + res.replace("\n", " ").substring(0, Math.min(300, res.length())) + "（耗时 " + (System.currentTimeMillis() - t0) + "ms）");
        return res;
    }

    public String repairConfig() throws Exception {
        long t0 = System.currentTimeMillis();
        String txId = Ops.txSnapshot("repair");
        StringBuilder report = new StringBuilder();
        if (!txId.isEmpty()) report.append("事务快照 ").append(txId).append("；");
        boolean changed = false;
        String netRaw = root("cat /data/adb/netproxy/config/netproxy.json 2>/dev/null");
        if (!netRaw.isEmpty()) {
            try {
                JSONObject netJ = new JSONObject(netRaw);
                if (!netJ.has("auto_start")) {
                    netJ.put("auto_start", true);
                    if (writeRootFile("/data/adb/netproxy/config/netproxy.json", netJ.toString())) {
                        changed = true;
                        report.append("auto_start 已补开；");
                    } else report.append("auto_start 字段缺失且写入失败；");
                } else if (!netJ.optBoolean("auto_start", true)) {
                    netJ.put("auto_start", true);
                    if (writeRootFile("/data/adb/netproxy/config/netproxy.json", netJ.toString())) {
                        changed = true;
                        report.append("auto_start 已开启；");
                    } else report.append("auto_start 写入失败；");
                } else report.append("auto_start 已开；");
            } catch (Exception e) {
                report.append("netproxy.json 解析失败；");
            }
        } else report.append("netproxy.json 不可读；");

        String singRaw = root("cat /data/adb/netproxy/config/singbox/config.json 2>/dev/null");
        if (!singRaw.isEmpty()) {
            try {
                JSONObject sj = new JSONObject(singRaw);
                JSONArray outs = sj.optJSONArray("outbounds");
                if (outs != null) {
                    boolean configDirty = false;
                    for (int i = 0; i < outs.length(); i++) {
                        JSONObject o = outs.optJSONObject(i);
                        if (o == null || !"Auto".equals(o.optString("tag"))) continue;
                        JSONArray arr = o.optJSONArray("outbounds");
                        if (arr != null) {
                            for (int j = arr.length() - 1; j >= 0; j--) {
                                if ("block".equals(arr.optString(j))) { arr.remove(j); configDirty = true; }
                            }
                        }
                        String ex = o.optString("exclude", "");
                        if (ex.isEmpty()) {
                            o.put("exclude", "剩余流量|距离下次重置|套餐到期|官网");
                            configDirty = true;
                            report.append("Auto 已补伪节点排除；");
                        }
                        if (!o.has("interval")) { o.put("interval", "5m"); configDirty = true; report.append("Auto 已补测速间隔；"); }
                        if (!o.has("tolerance")) { o.put("tolerance", 100); configDirty = true; report.append("Auto 已补容差；"); }
                        if (!o.has("idle_timeout")) { o.put("idle_timeout", "30m"); configDirty = true; report.append("Auto 已补空闲回收；"); }
                        if (o.optString("url", "").isEmpty()) { o.put("url", "https://www.gstatic.com/generate_204"); configDirty = true; report.append("Auto 已补测速地址；"); }
                    }
                    JSONObject route = sj.optJSONObject("route");
                    boolean playFound = false;
                    boolean ipv6Rule = false;
                    JSONArray rules = route != null ? route.optJSONArray("rules") : null;
                    if (rules != null) {
                        String[] playPkgs = new String[] {
                                "com.android.vending", "com.google.android.gms", "com.google.android.gsf",
                                "com.google.uid.shared", "com.google.android.play.games"
                        };
                        for (int i = 0; i < rules.length(); i++) {
                            JSONObject r = rules.optJSONObject(i);
                            if (r == null) continue;
                            if (r.optInt("ip_version", 0) == 6 && "IPv6".equals(r.optString("outbound", ""))) ipv6Rule = true;
                            JSONArray pkgs = r.optJSONArray("package_name");
                            if (pkgs == null || playFound || !"Proxy".equals(r.optString("outbound", ""))) continue;
                            playFound = true;
                            boolean added = false;
                            for (String target : playPkgs) {
                                boolean has = false;
                                for (int k = 0; k < pkgs.length(); k++) {
                                    if (target.equals(pkgs.optString(k))) { has = true; break; }
                                }
                                if (!has) { pkgs.put(target); added = true; }
                            }
                            if (added) { configDirty = true; report.append("Play 分流包名已补齐；"); }
                            else report.append("Play 分流完整；");
                        }
                    }
                    if (!playFound) report.append("Play 分流规则未找到（需定点处理）；");
                    report.append(ipv6Rule ? "IPv6 路由规则正常；" : "IPv6 路由规则未找到（需定点处理）；");
                    if (configDirty) {
                        if (writeRootFile("/data/adb/netproxy/config/singbox/config.json", sj.toString())) {
                            changed = true;
                        } else report.append("sing-box 配置写入失败；");
                    }
                    boolean ipv6 = false, autoFound = false;
                    for (int i = 0; i < outs.length(); i++) {
                        JSONObject o = outs.optJSONObject(i);
                        if (o == null) continue;
                        String tag = o.optString("tag");
                        if ("IPv6".equals(tag)) ipv6 = true;
                        if ("Auto".equals(tag)) autoFound = true;
                    }
                    report.append(ipv6 ? "IPv6 组正常；" : "IPv6 组缺失（需定点处理）；");
                    if (!autoFound) report.append("Auto 组缺失（需定点处理）；");
                    JSONObject dns = sj.optJSONObject("dns");
                    if (dns != null) {
                        String strategy = dns.optString("strategy", "");
                        JSONArray servers = dns.optJSONArray("servers");
                        int https = 0;
                        if (servers != null) {
                            for (int i = 0; i < servers.length(); i++) {
                                JSONObject s = servers.optJSONObject(i);
                                if (s != null && "https".equals(s.optString("type"))) https++;
                            }
                        }
                        report.append("DNS=").append(https).append(" 个 DoH/策略=").append(strategy.isEmpty() ? "未设" : strategy).append("；");
                    }
                }
            } catch (Exception e) {
                report.append("sing-box 配置解析失败；");
            }
        } else report.append("sing-box 配置不可读；");

        clearProxyPause();
        loadKeys();
        http(apiBase + "/service/restart", "POST", apiKey, new JSONObject());
        root("rm -f /data/adb/game-auto.paused");
        root("if [ -f /data/adb/start-extras.sh ]; then sh /data/adb/start-extras.sh >/dev/null 2>&1; fi");
        if (changed) report.append("已重启载入配置；");
        logAction("配置修复：" + report + "（耗时 " + (System.currentTimeMillis() - t0) + "ms）");
        return "配置修复完成：" + report + "已清暂停、重启 NetProxy 并拉起守护";
    }

    public String setGameMode(boolean on) throws Exception {
        loadKeys();
        if (on) {
            root("rm -f /data/adb/game-auto.paused");
            if ("1".equals(root("test -f /data/adb/game-auto.state && echo 1 || echo 0"))) {
                root("echo on > /data/adb/game-mode-status");
                return "游戏模式已在运行";
            }
            if ("1".equals(root("test -f /data/adb/game-mode.prev && echo 1 || echo 0"))) {
                root("echo on > /data/adb/game-mode-status");
                return "游戏模式已是开启";
            }
            JSONObject gd = groups();
            String cur = selected(gd, "Proxy");
            if (cur.isEmpty()) throw new Exception("读不到当前节点");
            String target = "Auto".equals(cur) ? selected(gd, "Auto") : cur;
            if (target.isEmpty()) throw new Exception("Auto 还没选出节点");
            root("printf '%s' " + q(cur) + " > /data/adb/game-mode.prev");
            if (!cur.equals(target)) {
                try { selectProxy(target); }
                catch (Exception e) { root("rm -f /data/adb/game-mode.prev"); throw e; }
            }
            root("echo on > /data/adb/game-mode-status");
            return "游戏模式已开启";
        }
        root("touch /data/adb/game-auto.paused");
        if ("1".equals(root("test -f /data/adb/game-auto.state && echo 1 || echo 0"))) {
            String content = root("cat /data/adb/game-auto.state");
            String[] lines = content.split("\\r?\\n");
            String prev = lines.length > 0 ? lines[0].trim() : "";
            String target = lines.length > 1 ? lines[1].trim() : "";
            String cur = selected(groups(), "Proxy");
            if (!prev.isEmpty() && (target.isEmpty() || cur.equals(target))) selectProxy(prev);
            root("rm -f /data/adb/game-auto.state /data/adb/game-mode.prev");
            root("echo off > /data/adb/game-mode-status");
            return "游戏模式已关闭";
        }
        if ("1".equals(root("test -f /data/adb/game-mode.prev && echo 1 || echo 0"))) {
            String prev = root("cat /data/adb/game-mode.prev");
            if (!prev.isEmpty()) selectProxy(prev);
            root("rm -f /data/adb/game-mode.prev");
        }
        root("echo off > /data/adb/game-mode-status");
        return "游戏模式已是关闭";
    }
}
