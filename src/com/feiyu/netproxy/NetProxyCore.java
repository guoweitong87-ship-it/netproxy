package com.feiyu.netproxy;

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

    private void selectProxy(String member) throws Exception {
        loadKeys();
        JSONObject svc = http(apiBase + "/service", "GET", apiKey, null);
        long started = svc.getJSONObject("data").optLong("core_started_at_millis", 0);
        JSONObject body = new JSONObject();
        body.put("group_tag", "Proxy");
        body.put("member_tag", member);
        body.put("core_started_at_millis", started);
        http(apiBase + "/policy-groups/select", "POST", apiKey, body);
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
            String p2 = root("test -f /sdcard/Download/DSH-Go/proxy-paused && echo 1 || echo 0");
            st.paused = "1".equals(p1) || "1".equals(p2);
        }
        return st;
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
            root("rm -f /data/adb/proxy-paused /sdcard/Download/DSH-Go/proxy-paused");
            return "代理已开启";
        }
        root("touch /data/adb/proxy-paused; mkdir -p /sdcard/Download/DSH-Go 2>/dev/null; touch /sdcard/Download/DSH-Go/proxy-paused");
        try {
            http(apiBase + "/service/stop", "POST", apiKey, new JSONObject());
        } catch (Exception e) {
            root("rm -f /data/adb/proxy-paused /sdcard/Download/DSH-Go/proxy-paused");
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
        root("rm -f /data/adb/proxy-paused /sdcard/Download/DSH-Go/proxy-paused");
        return "已清除代理暂停标志";
    }

    public String selfRepair() throws Exception {
        clearProxyPause();
        loadKeys();
        http(apiBase + "/service/restart", "POST", apiKey, new JSONObject());
        root("rm -f /data/adb/game-auto.paused");
        root("if [ -f /data/adb/start-extras.sh ]; then sh /data/adb/start-extras.sh >/dev/null 2>&1; fi");
        return "已清除暂停、重启 NetProxy 并拉起守护";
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
