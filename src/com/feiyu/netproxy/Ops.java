package com.feiyu.netproxy;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 5.1 实验功能：事务快照、演练、隐私体检、VPN 冲突、节点画像、WebDAV 同步、连接看板。 */
final class Ops {
    private static final String TXDIR = "/data/adb/netproxy-tx";
    private static final String NET = "/data/adb/netproxy/config/netproxy.json";
    private static final String SING = "/data/adb/netproxy/config/singbox/config.json";
    private static final String RULES = "/data/adb/netproxy-auto-rules.conf";
    private static final String GAMES = "/data/adb/game-mode-games.txt";

    private Ops() {}

    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("ops", Context.MODE_PRIVATE);
    }

    // ---------- 1. 事务快照 ----------
    static String txSnapshot(String label) {
        try {
            String id = Extras.root("id=$(date +%Y%m%d-%H%M%S); d=" + TXDIR + "/$id; mkdir -p \"$d\" && "
                    + "cp -p " + NET + " \"$d/net.json\" 2>/dev/null; "
                    + "cp -p " + SING + " \"$d/sing.json\" 2>/dev/null; "
                    + "cp -p " + RULES + " \"$d/rules.conf\" 2>/dev/null; "
                    + "cp -p " + GAMES + " \"$d/games.txt\" 2>/dev/null; "
                    + "printf '%s' " + q(label) + " > \"$d/label\"; echo $id").trim();
            if (!id.isEmpty()) Extras.root("cd " + TXDIR + " 2>/dev/null && ls -1t | tail -n +21 | while read x; do rm -rf \"$x\"; done");
            return id;
        } catch (Exception e) { return ""; }
    }

    static String txList() {
        String out = Extras.root("ls -1t " + TXDIR + " 2>/dev/null | head -20");
        if (out.isEmpty()) return "还没有事务快照";
        StringBuilder sb = new StringBuilder();
        for (String id : out.split("\n")) {
            String t = id.trim();
            if (t.isEmpty()) continue;
            String label = Extras.root("cat " + TXDIR + "/" + t + "/label 2>/dev/null");
            sb.append(t).append("  ").append(label).append("\n");
        }
        return sb.toString().trim();
    }

    static String txRestore(String id) {
        if (id == null || !id.matches("[0-9A-Za-z_.-]+")) return "ID 不合法";
        String d = TXDIR + "/" + id;
        String out = Extras.root("if [ -d " + d + " ]; then "
                + "[ -f " + d + "/net.json ] && cp -p " + d + "/net.json " + NET + "; "
                + "[ -f " + d + "/sing.json ] && cp -p " + d + "/sing.json " + SING + "; "
                + "[ -f " + d + "/rules.conf ] && cp -p " + d + "/rules.conf " + RULES + "; "
                + "[ -f " + d + "/games.txt ] && cp -p " + d + "/games.txt " + GAMES + "; "
                + "echo OK; else echo NO; fi");
        if (!out.contains("OK")) return "找不到快照：" + id;
        String r;
        try { r = new NetProxyCore().restartService(); } catch (Exception e) { r = "重启失败：" + e.getMessage(); }
        return "已还原快照 " + id + "；" + r;
    }

    private static String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    // ---------- 2. 网络消防演习（体检式） ----------
    static String drill(NetProxyCore core) {
        StringBuilder sb = new StringBuilder("网络消防演习（体检式，不做破坏性注入）\n");
        int pass = 0, fail = 0;
        NetProxyCore.State s = core.readState();
        boolean apiOk = s.serviceState != null && !s.serviceState.isEmpty();
        sb.append(apiOk ? "✓ " : "✗ ").append("NetProxy API：").append(apiOk ? s.serviceState : "读不到").append("\n");
        if (apiOk) pass++; else fail++;
        long t0 = System.currentTimeMillis();
        boolean netOk = probe204();
        int ms = (int) (System.currentTimeMillis() - t0);
        sb.append(netOk ? "✓ " : "✗ ").append("204 探测：").append(netOk ? ms + "ms" : "失败").append("\n");
        if (netOk) pass++; else fail++;
        String guard = Extras.root("pgrep -f netproxy-guard.sh 2>/dev/null | head -1");
        sb.append(guard.isEmpty() ? "✗ " : "✓ ").append("守护进程：").append(guard.isEmpty() ? "未在跑" : "在跑").append("\n");
        if (guard.isEmpty()) fail++; else pass++;
        String rules = Extras.root("pgrep -f netproxy-auto-rules.sh 2>/dev/null | head -1");
        sb.append(rules.isEmpty() ? "· " : "✓ ").append("条件守护：").append(rules.isEmpty() ? "未在跑（没开规则可忽略）" : "在跑").append("\n");
        if (!rules.isEmpty()) pass++;
        String scripts = Extras.root("ls /data/adb/netproxy-guard.sh /data/adb/game-auto.sh /data/adb/proxy-switch.sh 2>/dev/null | wc -l").trim();
        sb.append("脚本文件：").append(scripts.isEmpty() ? "?" : scripts).append(" 个；");
        String cfg = Extras.root("test -f " + NET + " && echo 1 || echo 0").trim();
        sb.append("配置：").append("1".equals(cfg) ? "在" : "缺失").append("\n");
        if (!"1".equals(cfg)) fail++;
        sb.append("结果：通过 ").append(pass).append(" 项，异常 ").append(fail).append(" 项");
        if (fail > 0) sb.append("。建议：").append(apiOk ? "先看守护与日志" : "检查 NetProxy 是否在运行、是否被其他 VPN 占用");
        return sb.toString().trim();
    }


    /** 真实故障注入：kill 核心进程，等守护自愈；超时则手动恢复并把结论写清楚。 */
    static String drillLive(NetProxyCore core) {
        StringBuilder sb = new StringBuilder("网络消防演习（真实故障注入）\n");
        NetProxyCore.State before = core.readState();
        if (!"ready".equals(before.serviceState)) {
            return "先让服务就绪再做真实演练（当前：" + (before.serviceState.isEmpty() ? "未知" : before.serviceState) + "）";
        }
        JSONObject sd = core.serviceData();
        long pid = 0;
        if (sd != null) {
            pid = sd.optLong("pid", 0);
            if (pid <= 0) pid = sd.optLong("worker_pid", 0);
            if (pid <= 0) pid = sd.optLong("core_pid", 0);
            if (pid <= 0) {
                JSONObject w = sd.optJSONObject("worker");
                if (w != null) pid = w.optLong("pid", 0);
            }
        }
        if (pid <= 0) {
            String ps = Extras.root("pgrep -f sing-box 2>/dev/null | head -1").trim();
            try { pid = Long.parseLong(ps); } catch (Exception ignored) {}
        }
        if (pid <= 0) return "读不到核心 pid，放弃注入（不做盲杀）";
        sb.append("① 注入：kill -9 ").append(pid).append("\n");
        Extras.root("kill -9 " + pid + " 2>/dev/null");
        long t0 = System.currentTimeMillis();
        boolean back = false;
        while (System.currentTimeMillis() - t0 < 55000) {
            try { Thread.sleep(3000); } catch (InterruptedException e) { break; }
            NetProxyCore.State st = core.readState();
            if ("ready".equals(st.serviceState)) { back = true; break; }
        }
        long used = (System.currentTimeMillis() - t0) / 1000;
        if (back) {
            sb.append("② 自愈：").append(used).append(" 秒后回到 ready ✓\n");
        } else {
            sb.append("② 自愈：").append(used).append(" 秒内未恢复 ✗，手动重启补救\n");
            try { core.restartService(); sb.append("   已手动重启，请刷新状态确认\n"); }
            catch (Exception e) { sb.append("   手动重启也失败：").append(e.getMessage()).append("\n"); }
        }
        boolean net = probe204();
        sb.append(net ? "③ 探测：204 通 ✓\n" : "③ 探测：204 仍失败 ✗\n");
        sb.append("结论：").append(back && net ? "守护能在核心被杀后自愈，链路可用。" : "自愈链路有问题，建议看 netproxy-guard.log 并适当调大守护频率。");
        return sb.toString().trim();
    }

    static boolean probe204() {
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL("https://www.gstatic.com/generate_204").openConnection();
            hc.setConnectTimeout(5000);
            hc.setReadTimeout(8000);
            int code = hc.getResponseCode();
            hc.disconnect();
            return code >= 200 && code < 400;
        } catch (Exception e) { return false; }
    }

    // ---------- 3. 隐私体检 ----------
    static String privacyCheck() {
        StringBuilder sb = new StringBuilder("隐私泄漏体检\n");
        String ip = httpGet("https://api.ipify.org");
        sb.append("出口 IP：").append(ip.isEmpty() ? "取不到（网络不通或接口被拦）" : ip.trim()).append("\n");
        String v6 = httpGet("https://api64.ipify.org");
        boolean hasV6 = v6.contains(":");
        sb.append(hasV6 ? "IPv6：可达（" + v6.trim() + "）——若节点只走 IPv4，存在 IPv6 直连泄漏风险\n"
                : "IPv6：不可达或已被接管，未见泄漏\n");
        String dns = httpGet("https://dns.google/resolve?name=www.example.com&type=A");
        boolean dnsOk = dns.contains("\"Status\":0") || dns.contains("\"Status\": 0");
        sb.append("DNS 解析（DoH 对照）：").append(dnsOk ? "正常" : "失败").append("\n");
        String geo = httpGet("https://ipinfo.io/json");
        String country = "";
        if (geo.contains("\"country\"")) {
            int i = geo.indexOf("\"country\"");
            int q1 = geo.indexOf('"', geo.indexOf(':', i) + 1);
            int q2 = geo.indexOf('"', q1 + 1);
            if (q1 > 0 && q2 > q1) country = geo.substring(q1 + 1, q2);
        }
        sb.append("出口国家：").append(country.isEmpty() ? "未知（ipinfo 不通）" : country).append("\n");
        sb.append("WebRTC：Android App 无浏览器 WebRTC，不适用\n");
        sb.append("建议：IPv6 可达时在 NetProxy 里确认 IPv6 组与路由接管生效；DNS 失败先查分流规则。");
        return sb.toString().trim();
    }

    private static String httpGet(String u) {
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(u).openConnection();
            hc.setConnectTimeout(6000);
            hc.setReadTimeout(8000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            int code = hc.getResponseCode();
            InputStream in = code >= 400 ? hc.getErrorStream() : hc.getInputStream();
            StringBuilder sb = new StringBuilder();
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
            }
            hc.disconnect();
            return code >= 400 ? "" : sb.toString().trim();
        } catch (Exception e) { return ""; }
    }

    // ---------- 4. VPN 冲突协同 ----------
    static String vpnCheck(Context c) {
        StringBuilder sb = new StringBuilder("VPN 通道检查\n");
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Network[] nets = cm.getAllNetworks();
                int vpn = 0, other = 0;
                for (Network n : nets) {
                    NetworkCapabilities cap = cm.getNetworkCapabilities(n);
                    if (cap == null) continue;
                    if (cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) vpn++;
                    if (cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) other++;
                }
                sb.append("系统网络：VPN ").append(vpn).append(" 个，物理网络 ").append(other).append(" 个\n");
            }
            String tuns = Extras.root("ls /sys/class/net 2>/dev/null | grep -c '^tun'").trim();
            int tn = 0;
            try { tn = Integer.parseInt(tuns); } catch (Exception ignored) {}
            sb.append("tun 网卡数量：").append(tn).append("\n");
            if (tn > 1) sb.append("发现多个 tun：可能有其他 VPN/加速器同时占用通道，NetProxy 会被挤掉。建议先停掉另一个 VPN 再开鲸鱼代理。\n");
            else if (tn == 1) sb.append("只有一个 tun：当前正常。\n");
            NetProxyCore.State s = new NetProxyCore().readState();
            if (tn > 0 && !"ready".equals(s.serviceState))
                sb.append("VPN 通道被占用而 NetProxy 未就绪：多半是别的 VPN 在抢，关掉它再看状态。\n");
        } catch (Exception e) {
            sb.append("读网络状态失败：").append(e.getMessage()).append("\n");
        }
        sb.append("说明：Android 同时只允许一个 VPN，游戏加速器与其他代理会互相踢。");
        return sb.toString().trim();
    }

    // ---------- 5. 节点画像 ----------
    static String nodeProfile(NetProxyCore core) {
        JSONArray arr = core.autoNodes();
        if (arr.length() == 0) return "读不到 Auto 组节点（服务未就绪或配置不可读）";
        List<String[]> list = new ArrayList<String[]>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String tag = o.optString("tag", "");
            int delay = o.optInt("delay", 0);
            if (tag.isEmpty() || "block".equals(tag)) continue;
            list.add(new String[] { tag, String.valueOf(delay) });
        }
        Collections.sort(list, new Comparator<String[]>() {
            @Override public int compare(String[] a, String[] b) {
                return Integer.parseInt(a[1]) - Integer.parseInt(b[1]);
            }
        });
        int fake = 0, real = 0;
        Map<String, Integer> regionBest = new HashMap<String, Integer>();
        StringBuilder sb = new StringBuilder("节点画像\n");
        for (String[] r : list) {
            String t = r[0];
            int d = Integer.parseInt(r[1]);
            boolean isFake = t.contains("到期") || t.contains("流量") || t.contains("剩余") || t.contains("官网") || t.contains("套餐");
            if (isFake) { fake++; continue; }
            real++;
            String region = regionOf(t);
            Integer cur = regionBest.get(region);
            if (cur == null || d < cur) regionBest.put(region, d);
        }
        sb.append("有效节点 ").append(real).append(" 个；伪节点 ").append(fake).append(" 个（到期/流量/官网，建议停用）\n");
        for (Map.Entry<String, Integer> e : regionBest.entrySet())
            sb.append("· ").append(e.getKey()).append("：最快 ").append(e.getValue() > 0 ? e.getValue() + "ms" : "未测速").append("\n");
        sb.append("\n延迟前 5：\n");
        int n = 0;
        for (String[] r : list) {
            if (n >= 5) break;
            if (r[1].equals("0")) continue;
            sb.append("· ").append(r[0]).append(" · ").append(r[1]).append("ms\n");
            n++;
        }
        return sb.toString().trim();
    }

    private static String regionOf(String tag) {
        String t = tag.toUpperCase(Locale.US);
        if (t.contains("香港") || t.contains("HK")) return "香港";
        if (t.contains("日本") || t.contains("JP") || t.contains("东京")) return "日本";
        if (t.contains("新加坡") || t.contains("SG")) return "新加坡";
        if (t.contains("台湾") || t.contains("TW")) return "台湾";
        if (t.contains("美国") || t.contains("US")) return "美国";
        if (t.contains("韩国") || t.contains("KR")) return "韩国";
        return "其他";
    }

    // ---------- 6. WebDAV 同步 ----------
    static String webdavUpload(Context c) {
        String url = p(c).getString("davUrl", "").trim();
        if (url.isEmpty()) return "还没填 WebDAV 地址";
        try {
            JSONObject o = new JSONObject();
            o.put("rules", Extras.rulesText(c));
            o.put("schedules", Extras.schedules(c));
            o.put("memory", Extras.aiMemory(c));
            o.put("games", Extras.root("cat " + GAMES + " 2>/dev/null"));
            byte[] b = o.toString().getBytes(StandardCharsets.UTF_8);
            HttpURLConnection hc = (HttpURLConnection) new URL(url).openConnection();
            hc.setRequestMethod("PUT");
            hc.setConnectTimeout(10000);
            hc.setReadTimeout(15000);
            hc.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            auth(hc, c);
            hc.setDoOutput(true);
            hc.setFixedLengthStreamingMode(b.length);
            OutputStream os = hc.getOutputStream();
            os.write(b);
            os.close();
            int code = hc.getResponseCode();
            hc.disconnect();
            return code >= 200 && code < 300 ? "已上传到 WebDAV（HTTP " + code + "）" : "上传失败：HTTP " + code;
        } catch (Exception e) {
            return "上传失败：" + e.getMessage();
        }
    }

    static String webdavDownload(Context c) {
        String url = p(c).getString("davUrl", "").trim();
        if (url.isEmpty()) return "还没填 WebDAV 地址";
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(url).openConnection();
            hc.setConnectTimeout(10000);
            hc.setReadTimeout(15000);
            auth(hc, c);
            int code = hc.getResponseCode();
            if (code >= 400) { hc.disconnect(); return "下载失败：HTTP " + code; }
            BufferedReader r = new BufferedReader(new InputStreamReader(hc.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            hc.disconnect();
            JSONObject o = new JSONObject(sb.toString());
            if (o.has("rules")) Extras.saveRules(c, o.optString("rules"));
            if (o.has("schedules")) Extras.setSchedules(c, o.optString("schedules"));
            if (o.has("memory")) Extras.setAiMemory(c, o.optString("memory"));
            String games = o.optString("games", "");
            if (!games.isEmpty()) Extras.root("printf '%s' " + q(games) + " > " + GAMES);
            return "已从 WebDAV 拉取并导入";
        } catch (Exception e) {
            return "下载失败：" + e.getMessage();
        }
    }

    private static void auth(HttpURLConnection hc, Context c) {
        String u = p(c).getString("davUser", "");
        String pw = p(c).getString("davPass", "");
        if (!u.isEmpty()) {
            String t = android.util.Base64.encodeToString((u + ":" + pw).getBytes(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP);
            hc.setRequestProperty("Authorization", "Basic " + t);
        }
    }

    // ---------- 7. 连接看板 ----------
    static String connections(NetProxyCore core) {
        JSONObject j = core.clashConnections();
        if (j == null) return "读不到连接列表（Clash API 不可用或服务未就绪）";
        JSONArray arr = j.optJSONArray("connections");
        if (arr == null || arr.length() == 0) return "当前没有活动连接";
        Map<String, long[]> agg = new HashMap<String, long[]>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject c = arr.optJSONObject(i);
            if (c == null) continue;
            JSONObject md = c.optJSONObject("metadata");
            String host = md != null ? md.optString("host", md.optString("destinationIP", "")) : "";
            if (host.isEmpty()) host = "未知";
            long dl = c.optLong("download", 0) + c.optLong("upload", 0);
            long[] v = agg.get(host);
            if (v == null) { v = new long[2]; agg.put(host, v); }
            v[0] += dl;
            v[1]++;
        }
        List<Map.Entry<String, long[]>> list = new ArrayList<Map.Entry<String, long[]>>(agg.entrySet());
        Collections.sort(list, new Comparator<Map.Entry<String, long[]>>() {
            @Override public int compare(Map.Entry<String, long[]> a, Map.Entry<String, long[]> b) {
                return Long.compare(b.getValue()[0], a.getValue()[0]);
            }
        });
        StringBuilder sb = new StringBuilder("当前连接 ").append(arr.length()).append(" 条\n");
        for (int i = 0; i < Math.min(8, list.size()); i++) {
            Map.Entry<String, long[]> e = list.get(i);
            sb.append("· ").append(e.getKey()).append(" · ").append(e.getValue()[1]).append(" 条 · ")
                    .append(e.getValue()[0] / 1024).append(" KB\n");
        }
        return sb.toString().trim();
    }
}
