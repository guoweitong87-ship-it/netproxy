package com.feiyu.netproxy;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Enumeration;

/** 局域网网页控制台：手机开一个小的 HTTP 服务，电脑浏览器凭 token 看状态、切代理。 */
final class LanServer {
    private static ServerSocket server;
    private static Thread thread;
    private static String token = "";
    private static final int PORT = 8765;
    private static boolean english = false;

    private LanServer() {}

    static boolean running() {
        return server != null && !server.isClosed();
    }

    static int port() { return PORT; }

    static String token() { return token; }

    static String url() {
        String ip = localIp();
        if (ip.isEmpty() || !running()) return "";
        return "http://" + ip + ":" + PORT + "/t/" + token + "/";
    }

    private static String localIp() {
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis != null && nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) return a.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    static synchronized String start(final Context ctx) {
        english = I18n.isEnglish(ctx);
        if (running()) return (english ? "Already running: " : "已在运行：") + url();
        try {
            SecureRandom r = new SecureRandom();
            byte[] b = new byte[9];
            r.nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            token = sb.toString();
            server = new ServerSocket(PORT);
            thread = new Thread(new Runnable() {
                @Override public void run() {
                    while (running()) {
                        try {
                            final Socket s = server.accept();
                            new Thread(new Runnable() {
                                @Override public void run() { handle(ctx, s); }
                            }).start();
                        } catch (Exception e) {
                            if (server == null || server.isClosed()) break;
                        }
                    }
                }
            });
            thread.setDaemon(true);
            thread.start();
            return "局域网控制台已开启：" + url();
        } catch (Exception e) {
            server = null;
            return "启动失败：" + e.getMessage();
        }
    }

    static synchronized String stop() {
        try { if (server != null) server.close(); } catch (Exception ignored) {}
        server = null;
        token = "";
        return "局域网控制台已关闭";
    }

    private static void handle(Context ctx, Socket s) {
        try {
            s.setSoTimeout(5000);
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            String line = r.readLine();
            if (line == null) { s.close(); return; }
            String[] p = line.split(" ");
            String method = p.length > 0 ? p[0] : "GET";
            String path = p.length > 1 ? p[1] : "/";
            // 排空请求头
            String h;
            int len = 0;
            while ((h = r.readLine()) != null && !h.isEmpty()) {
                if (h.toLowerCase().startsWith("content-length:")) {
                    try { len = Integer.parseInt(h.substring(15).trim()); } catch (Exception ignored) {}
                }
            }
            if (len > 0 && len < 4096) {
                char[] buf = new char[len];
                r.read(buf);
            }
            String prefix = "/t/" + token + "/";
            if (!path.startsWith(prefix)) {
                respond(s, 403, "text/plain; charset=utf-8", "token wrong");
                return;
            }
            String route = path.substring(prefix.length());
            if (route.isEmpty()) route = "index";
            NetProxyCore core = new NetProxyCore();
            if ("index".equals(route) || route.startsWith("?")) {
                respond(s, 200, "text/html; charset=utf-8", html());
                return;
            }
            if (route.startsWith("api/state")) {
                NetProxyCore.State st = core.readState();
                StringBuilder sb = new StringBuilder("{");
                sb.append("\"service\":\"").append(esc(st.serviceState)).append("\",");
                sb.append("\"proxy\":\"").append(esc(st.proxy)).append("\",");
                sb.append("\"auto\":\"").append(esc(st.auto)).append("\",");
                sb.append("\"speed\":\"").append(esc(st.speed)).append("\",");
                sb.append("\"paused\":").append(st.paused).append(",");
                sb.append("\"game\":").append(st.gameModeActive).append(",");
                sb.append("\"error\":\"").append(esc(st.error)).append("\"");
                sb.append("}");
                respond(s, 200, "application/json; charset=utf-8", sb.toString());
                return;
            }
            if (route.startsWith("api/")) {
                String act = route.substring(4);
                String res;
                try {
                    if ("proxy_on".equals(act)) res = core.setProxyEnabled(true);
                    else if ("proxy_off".equals(act)) res = core.setProxyEnabled(false);
                    else if ("game_on".equals(act)) res = core.setGameMode(true);
                    else if ("game_off".equals(act)) res = core.setGameMode(false);
                    else if ("restart".equals(act)) res = core.restartService();
                    else if ("self_repair".equals(act)) res = core.selfRepair();
                    else res = "未知动作";
                } catch (Exception e) { res = "失败：" + e.getMessage(); }
                respond(s, 200, "text/plain; charset=utf-8", res == null ? "完成" : res);
                return;
            }
            respond(s, 404, "text/plain; charset=utf-8", "not found");
        } catch (Exception ignored) {
        } finally {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }

    private static void respond(Socket s, int code, String type, String body) {
        try {
            byte[] b = body.getBytes(StandardCharsets.UTF_8);
            String head = "HTTP/1.1 " + code + (code == 200 ? " OK" : " ERR") + "\r\n"
                    + "Content-Type: " + type + "\r\n"
                    + "Content-Length: " + b.length + "\r\n"
                    + "Cache-Control: no-store\r\n"
                    + "Connection: close\r\n\r\n";
            OutputStream out = s.getOutputStream();
            out.write(head.getBytes(StandardCharsets.UTF_8));
            out.write(b);
            out.flush();
        } catch (Exception ignored) {}
    }

    private static String html() {
        String title = english ? "FeiyuNetProxy · LAN console" : "鲸鱼代理 · 局域网控制台";
        String serviceK = english ? "Service" : "服务";
        String nodesK = english ? "Exit / Auto / Speed" : "出口 / Auto / Speed";
        String flagsK = english ? "Paused / Game mode" : "暂停 / 游戏模式";
        String b1 = english ? "Proxy on" : "开启代理";
        String b2 = english ? "Proxy off" : "关闭代理";
        String b3 = english ? "Game mode on" : "游戏模式开";
        String b4 = english ? "Game mode off" : "游戏模式关";
        String b5 = english ? "Self-repair" : "自修复";
        String ready = english ? "Ready" : "就绪";
        String unknown = english ? "unknown" : "未知";
        String paused = english ? "Paused " : "暂停 ";
        String yes = english ? "yes" : "是";
        String no = english ? "no" : "否";
        String game = english ? " · Game mode " : " · 游戏模式 ";
        String on = english ? "on" : "开";
        String off = english ? "off" : "关";
        String running = english ? "Running…" : "执行中…";
        String failed = english ? "Failed " : "失败 ";
        return "<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>"
                + "<title>" + title + "</title>"
                + "<style>body{background:#050A13;color:#F3F8FD;font-family:sans-serif;margin:0;padding:18px}"
                + ".card{background:#0B1624;border:1px solid #1C334A;border-radius:18px;padding:16px;margin-top:12px}"
                + "h1{font-size:20px;margin:0 0 8px}.k{color:#8BA1B7;font-size:13px}.v{font-size:15px}"
                + "button{background:#76EEFF;color:#031015;border:0;border-radius:12px;padding:10px 14px;margin:6px 6px 0 0;font-size:14px}"
                + "button.d{background:#1C334A;color:#E8F6FF}.m{background:#111E2E;border-radius:12px;padding:10px;margin-top:10px;font-size:12px;white-space:pre-wrap}"
                + "</style><h1>" + title + "</h1>"
                + "<div class=card><div class=k>" + serviceK + "</div><div class=v id=service>…</div>"
                + "<div class=k style='margin-top:8px'>" + nodesK + "</div><div class=v id=nodes>…</div>"
                + "<div class=k style='margin-top:8px'>" + flagsK + "</div><div class=v id=flags>…</div></div>"
                + "<div class=card><button onclick=\"act('proxy_on')\">" + b1 + "</button>"
                + "<button class=d onclick=\"act('proxy_off')\">" + b2 + "</button>"
                + "<button onclick=\"act('game_on')\">" + b3 + "</button>"
                + "<button class=d onclick=\"act('game_off')\">" + b4 + "</button>"
                + "<button class=d onclick=\"act('self_repair')\">" + b5 + "</button>"
                + "<div class=m id=out>" + ready + "</div></div>"
                + "<script>const base=location.pathname;"
                + "async function load(){try{const j=await (await fetch(base+'api/state')).json();"
                + "document.getElementById('service').textContent=j.service||'" + unknown + "';"
                + "document.getElementById('nodes').textContent=(j.proxy||'—')+' / '+(j.auto||'—')+' / '+(j.speed||'—');"
                + "document.getElementById('flags').textContent='" + paused + "'+(j.paused?'" + yes + "':'" + no + "')+'" + game + "'+(j.game?'" + on + "':'" + off + "');"
                + "}catch(e){}}"
                + "async function act(a){const o=document.getElementById('out');o.textContent='" + running + "';"
                + "try{o.textContent=await (await fetch(base+'api/'+a)).text();}catch(e){o.textContent='" + failed + "'+e;}setTimeout(load,500);}"
                + "load();setInterval(load,5000);</script>";
    }
}
