package com.feiyu.netproxy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 7.0 extras: cache, guard notice, script version, condition rules, delay history,
 *  game list import/export, rollback, config diff, update check, AI memory, schedules,
 *  direct-app rules. */
final class Extras {
    static final String DIR = "/sdcard/Download/FeiyuNetProxy";
    static final String DIR_OLD = "/sdcard/Download/DSH-Go";
    private static final String NAME = "extras";
    private static final String CONF = "/data/adb/netproxy-auto-rules.conf";
    private static final String GAMES = "/data/adb/game-mode-games.txt";
    private static final String SING = "/data/adb/netproxy/config/singbox/config.json";
    private static final String NET = "/data/adb/netproxy/config/netproxy.json";

    private Extras() {}

    static SharedPreferences p(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    // ---------- root ----------
    static String root(String cmd) {
        Process pr = null;
        try {
            pr = new ProcessBuilder(RootShell.suPath(), "-c", cmd).redirectErrorStream(true).start();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(pr.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            pr.waitFor();
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        } finally {
            if (pr != null) try { pr.destroy(); } catch (Exception ignored) {}
        }
    }

    private static String q(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private static boolean writeFile(String path, String content) {
        try {
            String b64 = Base64.encodeToString(content.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
            String out = root("umask 077; printf '%s' '" + b64 + "' | base64 -d > '" + path + ".tmp' && mv '" + path + ".tmp' '" + path + "' && echo WRITE_OK");
            return out.contains("WRITE_OK");
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- 1. 状态缓存 ----------
    static void saveState(Context c, String summary) {
        p(c).edit().putString("stateCache", summary).putLong("stateAt", System.currentTimeMillis()).commit();
    }

    static String cachedState(Context c) {
        return p(c).getString("stateCache", "");
    }

    static String cachedAt(Context c) {
        long t = p(c).getLong("stateAt", 0);
        if (t == 0) return "";
        return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(new Date(t));
    }

    // ---------- 2. 守护通知 ----------
    static void notifyGuard(Context c, String title, String text) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            String id = "feiyu_guard";
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(id, "守护提醒", NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(ch);
            }
            Intent i = new Intent(c, MainActivity.class);
            PendingIntent pi;
            if (Build.VERSION.SDK_INT >= 23) {
                pi = PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            } else {
                pi = PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, id) : new Notification.Builder(c);
            b.setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(text)
                    .setContentIntent(pi).setAutoCancel(true);
            nm.notify(1001, b.build());
        } catch (Exception ignored) {}
    }

    // ---------- 3. 脚本版本 ----------
    static void setScriptVersion(Context c, String v) {
        if (v != null && !v.isEmpty()) p(c).edit().putString("scriptVer", v).commit();
    }

    static String scriptVersion(Context c) {
        return p(c).getString("scriptVer", "");
    }

    // ---------- 4. 条件自动切换规则 ----------
    static String rulesText(Context c) {
        return p(c).getString("rulesText", "enabled=0\n");
    }

    static void saveRules(Context c, String text) {
        Ops.txSnapshot("rules");
        p(c).edit().putString("rulesText", text).commit();
        writeFile(CONF, text);
        // 确保守护在跑
        root("sh -c 'if [ -f /data/adb/netproxy-auto-rules.sh ]; then " +
                "p=$(cat /data/adb/netproxy-auto-rules.pid 2>/dev/null); " +
                "[ -n \"$p\" ] && kill -0 \"$p\" 2>/dev/null || " +
                "(setsid sh /data/adb/netproxy-auto-rules.sh daemon >/dev/null 2>&1 &) ; fi'");
    }

    // ---------- 5. 节点延迟历史 ----------
    static void recordDelays(Context c, JSONObject delays) {
        if (delays == null) return;
        try {
            JSONObject hist = new JSONObject(p(c).getString("delayHist", "{}"));
            long now = System.currentTimeMillis();
            JSONArray keys = delays.names();
            if (keys == null) return;
            for (int i = 0; i < keys.length(); i++) {
                String k = keys.getString(i);
                int v = delays.optInt(k, 0);
                if (v <= 0) continue;
                JSONArray arr = hist.optJSONArray(k);
                if (arr == null) arr = new JSONArray();
                arr.put(now);
                arr.put(v);
                // 只保留最近 5 次（10 个数）
                while (arr.length() > 10) arr = trimFront(arr);
                hist.put(k, arr);
            }
            p(c).edit().putString("delayHist", hist.toString()).commit();
            // 同步一份到 /data/adb，供选节点时做降温判断
            StringBuilder lines = new StringBuilder();
            for (int i = 0; i < keys.length(); i++) {
                String k = keys.getString(i);
                int v = delays.optInt(k, 0);
                if (v > 0) lines.append(k.replace("\n", " ")).append(' ').append(v).append('\n');
            }
            if (lines.length() > 0) {
                String b64 = Base64.encodeToString(lines.toString().getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
                root("printf '%s' '" + b64 + "' | base64 -d >> /data/adb/netproxy-delay-hist.tmp; " +
                        "tail -n 60 /data/adb/netproxy-delay-hist.tmp 2>/dev/null > /data/adb/netproxy-delay-hist; rm -f /data/adb/netproxy-delay-hist.tmp");
            }
        } catch (Exception ignored) {}
    }

    private static JSONArray trimFront(JSONArray a) throws Exception {
        JSONArray o = new JSONArray();
        for (int i = 2; i < a.length(); i++) o.put(a.get(i));
        return o;
    }

    static String delayReport(Context c) {
        try {
            JSONObject hist = new JSONObject(p(c).getString("delayHist", "{}"));
            JSONArray keys = hist.names();
            if (keys == null || keys.length() == 0) return "还没有测速记录";
            StringBuilder sb = new StringBuilder();
            SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.getDefault());
            for (int i = 0; i < keys.length(); i++) {
                String k = keys.getString(i);
                JSONArray a = hist.optJSONArray(k);
                if (a == null || a.length() < 2) continue;
                sb.append(k).append("：");
                for (int j = Math.max(0, a.length() - 6); j < a.length(); j += 2) {
                    sb.append(a.optInt(j + 1)).append("ms");
                    if (j + 2 < a.length()) sb.append(" / ");
                }
                sb.append("\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "读不到测速记录";
        }
    }

    // ---------- 6. 游戏列表导入导出 ----------
    static String exportGames(Context c) {
        try {
            String raw = root("cat " + GAMES + " 2>/dev/null");
            File dir = new File(DIR);
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "game-list.txt");
            FileOutputStream o = new FileOutputStream(f);
            o.write(raw.getBytes(StandardCharsets.UTF_8));
            o.close();
            return "已导出 " + raw.split("\n").length + " 行到 " + f.getAbsolutePath();
        } catch (Exception e) {
            return "导出失败：" + e.getMessage();
        }
    }

    static String importGames(Context c) {
        try {
            File f = new File(DIR, "game-list.txt");
            File old = new File(DIR_OLD, "game-list.txt");
            if (!f.exists() && old.exists()) f = old;
            if (!f.exists()) return "没找到 " + f.getAbsolutePath();
            InputStreamReader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8);
            BufferedReader br = new BufferedReader(r);
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && line.matches("[A-Za-z0-9_.]+")) sb.append(line).append("\n");
            }
            br.close();
            if (sb.length() == 0) return "文件里没有合法包名";
            writeFile(GAMES, sb.toString());
            return "已导入 " + sb.toString().split("\n").length + " 个包名";
        } catch (Exception e) {
            return "导入失败：" + e.getMessage();
        }
    }

    // ---------- 7. 一键回滚 ----------
    static String rollback(Context c) {
        try {
            String out1 = root("if [ -f " + NET + ".bak ]; then cp -p " + NET + " " + NET + ".cur && cp -p " + NET + ".bak " + NET + " && echo NET_OK; else echo NET_NO_BAK; fi");
            String out2 = root("if [ -f " + SING + ".bak ]; then cp -p " + SING + " " + SING + ".cur && cp -p " + SING + ".bak " + SING + " && echo SING_OK; else echo SING_NO_BAK; fi");
            if (!out1.contains("NET_OK") && !out2.contains("SING_OK")) return "没有可回滚的备份（.bak）";
            // 重启 NetProxy 让配置生效
            NetProxyCore core = new NetProxyCore();
            String rs;
            try { rs = core.restartService(); } catch (Exception e) { rs = "重启失败：" + e.getMessage(); }
            return "已用 .bak 还原：netproxy=" + out1.replace("\n", " ") + "；singbox=" + out2.replace("\n", " ") + "；" + rs;
        } catch (Exception e) {
            return "回滚失败：" + e.getMessage();
        }
    }

    // ---------- 8. 配置对比 ----------
    static String diffConfig(Context c, String which) {
        try {
            String path = "net".equals(which) ? NET : SING;
            String cur = root("cat " + path + " 2>/dev/null");
            String bak = root("cat " + path + ".bak 2>/dev/null");
            if (cur.isEmpty()) return "读不到当前配置";
            if (bak.isEmpty()) return "没有 .bak 备份，无法对比";
            StringBuilder sb = new StringBuilder();
            String[] a = bak.split("\n");
            String[] b = cur.split("\n");
            int n = Math.min(a.length, b.length);
            int diffs = 0;
            for (int i = 0; i < n; i++) {
                if (!a[i].trim().equals(b[i].trim())) {
                    sb.append("L").append(i + 1).append(" 旧: ").append(cut(a[i])).append("\n");
                    sb.append("L").append(i + 1).append(" 新: ").append(cut(b[i])).append("\n");
                    diffs++;
                    if (diffs >= 30) { sb.append("…差异过多，只列前 30 处\n"); break; }
                }
            }
            if (a.length != b.length) sb.append("行数：旧 ").append(a.length).append(" → 新 ").append(b.length).append("\n");
            if (diffs == 0 && a.length == b.length) return "与备份一致，没有差异";
            return sb.toString().trim();
        } catch (Exception e) {
            return "对比失败：" + e.getMessage();
        }
    }

    private static String cut(String s) {
        String t = s.trim();
        return t.length() > 90 ? t.substring(0, 90) + "…" : t;
    }

    // ---------- 9. 自动更新检查 ----------
    static final String DEFAULT_REPO = "guoweitong87-ship-it/netproxy";
    static final String RELEASES_URL = "https://github.com/guoweitong87-ship-it/netproxy/releases/latest";

    static String updateRepo(Context c) {
        String r = p(c).getString("updateRepo", "").trim();
        return r.isEmpty() ? DEFAULT_REPO : r;
    }

    static class ReleaseInfo {
        String tag = "", name = "", body = "", url = "", publishedAt = "";
        final List<String> assetNames = new ArrayList<String>();
        final List<String> assetUrls = new ArrayList<String>();
        final List<Long> assetSizes = new ArrayList<Long>();
    }

    private static ReleaseInfo parseRelease(JSONObject j) {
        ReleaseInfo rel = new ReleaseInfo();
        rel.tag = j.optString("tag_name", "");
        rel.name = j.optString("name", "");
        rel.body = j.optString("body", "");
        rel.url = j.optString("html_url", "");
        rel.publishedAt = j.optString("published_at", "");
        JSONArray assets = j.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.optJSONObject(i);
                if (a == null) continue;
                rel.assetNames.add(a.optString("name", ""));
                rel.assetUrls.add(a.optString("browser_download_url", ""));
                rel.assetSizes.add(a.optLong("size", 0));
            }
        }
        return rel;
    }

    private static String readAll(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        if (in != null) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
        }
        return sb.toString();
    }

    private static ReleaseInfo fetchAtomRelease(Context c, String repo) {
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(
                    "https://github.com/" + repo + "/releases.atom").openConnection();
            hc.setConnectTimeout(8000);
            hc.setReadTimeout(12000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            if (hc.getResponseCode() >= 400) { hc.disconnect(); return null; }
            String xml = readAll(hc.getInputStream());
            hc.disconnect();
            int es = xml.indexOf("<entry>");
            if (es < 0) return null;
            int ee = xml.indexOf("</entry>", es);
            String e = ee > es ? xml.substring(es, ee) : xml.substring(es);
            ReleaseInfo rel = new ReleaseInfo();
            java.util.regex.Matcher mt = java.util.regex.Pattern.compile("<title>([^<]*)</title>").matcher(e);
            if (mt.find()) rel.name = mt.group(1).trim();
            java.util.regex.Matcher ml = java.util.regex.Pattern.compile("href=\"([^\"]*/releases/tag/[^\"]*)\"").matcher(e);
            if (ml.find()) {
                rel.url = ml.group(1);
                int slash = rel.url.lastIndexOf('/');
                if (slash >= 0 && slash + 1 < rel.url.length()) {
                    try { rel.tag = java.net.URLDecoder.decode(rel.url.substring(slash + 1), "UTF-8"); }
                    catch (Exception ex) { rel.tag = rel.url.substring(slash + 1); }
                }
            }
            if (rel.tag.isEmpty() && !rel.name.isEmpty()) {
                java.util.regex.Matcher mv = java.util.regex.Pattern.compile("(v?\\d+(?:\\.\\d+)*)").matcher(rel.name);
                if (mv.find()) rel.tag = mv.group(1);
            }
            java.util.regex.Matcher mc = java.util.regex.Pattern.compile("<content[^>]*>(.*?)</content>", java.util.regex.Pattern.DOTALL).matcher(e);
            if (mc.find()) {
                String body = mc.group(1);
                // 双重转义：先还原 &amp;，再还原其余实体（Atom 的 content 常是 &amp;gt; 这类）
                body = body.replace("&amp;", "&")
                        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                        .replace("&#39;", "'").replace("&#x27;", "'").replace("&nbsp;", " ");
                body = body.replaceAll("<br\\s*/?>", "\n").replaceAll("</p>", "\n")
                        .replaceAll("</li>", "\n").replaceAll("<li>", "• ").replaceAll("<[^>]+>", "").trim();
                rel.body = body;
            }
            if (rel.url.isEmpty() && !rel.tag.isEmpty()) {
                rel.url = "https://github.com/" + repo + "/releases/tag/" + rel.tag;
            }
            if (rel.tag.isEmpty()) return null;
            return rel;
        } catch (Exception e) {
            return null;
        }
    }

    static ReleaseInfo fetchLatestRelease(Context c) throws Exception {
        String repo = updateRepo(c);
        String cache = p(c).getString("releaseCacheJson", "");
        String etag = p(c).getString("releaseEtag", "");
        String body = "";
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(
                    "https://api.github.com/repos/" + repo + "/releases/latest").openConnection();
            hc.setConnectTimeout(8000);
            hc.setReadTimeout(12000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            hc.setRequestProperty("Accept", "application/vnd.github+json");
            if (!etag.isEmpty()) hc.setRequestProperty("If-None-Match", etag);
            int code = hc.getResponseCode();
            body = readAll(code >= 400 ? hc.getErrorStream() : hc.getInputStream());
            String newEtag = hc.getHeaderField("ETag");
            hc.disconnect();
            if (code == 304 && !cache.isEmpty()) {
                return parseRelease(new JSONObject(cache));
            }
            if (code == 200) {
                JSONObject j = new JSONObject(body);
                p(c).edit().putString("releaseCacheJson", body)
                        .putString("releaseEtag", newEtag == null ? "" : newEtag).commit();
                return parseRelease(j);
            }
            // 限流/被拒：退回 Atom feed（无 API 配额），再退回上次缓存
            if (code == 403 || code == 429 || code >= 500) {
                ReleaseInfo atom = fetchAtomRelease(c, repo);
                if (atom != null) return atom;
                if (!cache.isEmpty()) return parseRelease(new JSONObject(cache));
                if (code == 403 || code == 429) {
                    throw new Exception("HTTP " + code + "（GitHub API 限流，稍后再试或打开发布页）");
                }
            }
            throw new Exception("HTTP " + code);
        } catch (org.json.JSONException je) {
            if (!cache.isEmpty()) {
                try { return parseRelease(new JSONObject(cache)); } catch (Exception ignored) {}
            }
            throw je;
        }
    }

    /** 从随包 CHANGELOG（按当前语言）里取某个 tag 的条目，取不到返回空。 */
    static String localChangelogForTag(Context c, String tag) {
        try {
            if (tag == null) return "";
            String ver = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
            if (ver.isEmpty()) return "";
            String file = I18n.isEnglish(c) ? "changelog_en.md" : "changelog.md";
            InputStream in = c.getAssets().open(file);
            BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            boolean inSec = false;
            String line;
            while ((line = br.readLine()) != null) {
                String t = line.trim();
                if (t.startsWith("## ")) {
                    if (inSec) break;
                    if (t.contains(ver)) { inSec = true; }
                    continue;
                }
                if (inSec) {
                    if (t.startsWith("- ") || t.startsWith("* ")) out.append("• ").append(t.substring(2).trim()).append('\n');
                    else if (!t.isEmpty()) out.append(t).append('\n');
                }
            }
            br.close();
            return out.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }

    static String checkUpdate(Context c) {
        try {
            ReleaseInfo r = fetchLatestRelease(c);
            return "最新版本 " + r.tag + "\n" + r.url;
        } catch (Exception e) {
            return "检查失败：" + e.getMessage();
        }
    }

    static String downloadReleaseAsset(Context c, String assetName, String url) {
        try {
            if (url == null || url.isEmpty()) return "下载地址为空";
            android.app.DownloadManager dm = (android.app.DownloadManager)
                    c.getSystemService(Context.DOWNLOAD_SERVICE);
            android.app.DownloadManager.Request req = new android.app.DownloadManager.Request(
                    android.net.Uri.parse(url));
            req.setTitle("FeiyuNetProxy " + assetName);
            req.setDescription("APK 更新包");
            boolean apk = assetName != null && assetName.toLowerCase().endsWith(".apk");
            req.setMimeType(apk ? "application/vnd.android.package-archive" : "application/octet-stream");
            req.setDescription(apk ? "APK 更新包" : "源码 / 附件");
            req.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,
                    "FeiyuNetProxy/" + assetName);
            dm.enqueue(req);
            return "开始下载：" + assetName + " → Download/FeiyuNetProxy/" + assetName;
        } catch (Exception e) {
            return "下载失败：" + e.getMessage();
        }
    }

    static void autoCheckAppUpdate(Context c) {
        try {
            long last = p(c).getLong("appUpdateCheckedAt", 0);
            if (System.currentTimeMillis() - last < 24L * 3600L * 1000L) return;
            p(c).edit().putLong("appUpdateCheckedAt", System.currentTimeMillis()).commit();
            ReleaseInfo r = fetchLatestRelease(c);
            String ver = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            if (compareVer(r.tag, ver) > 0) {
                if (!r.tag.equals(p(c).getString("appUpdateNotifiedTag", ""))) {
                    p(c).edit().putString("appUpdateNotifiedTag", r.tag).commit();
                    notifyGuard(c, "发现新版本 " + r.tag, "打开 FeiyuNetProxy：更多功能 → 检查更新，查看更新说明并可下载");
                }
            }
        } catch (Exception ignored) {}
    }

    // ---------- 9.1 内核版本更新提醒 ----------
    static String cleanKernel(String v) {
        if (v == null) return "";
        return v.trim().replaceAll("\\s+(true|false)$", "");
    }

    static String kernelCurrent(Context c) {
        return cleanKernel(p(c).getString("kernelCurrent", ""));
    }

    static String kernelLatestTag(Context c) {
        return p(c).getString("kernelLatest", "");
    }

    static String kernelNotice(Context c) {
        return p(c).getString("kernelNotice", "");
    }

    static long kernelCheckedAt(Context c) {
        try { return Long.parseLong(p(c).getString("kernelCheckedAt", "0")); }
        catch (Exception e) { return 0; }
    }

    static boolean needKernelCheck(Context c, long intervalMs) {
        long last = kernelCheckedAt(c);
        return System.currentTimeMillis() - last > intervalMs;
    }

    private static int[] verNums(String v) {
        if (v == null) return new int[0];
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?").matcher(v);
        if (!m.find()) return new int[0];
        int[] out = new int[3];
        for (int i = 1; i <= 3; i++) {
            String g = m.group(i);
            try { out[i - 1] = g == null ? 0 : Integer.parseInt(g); } catch (Exception e) { out[i - 1] = 0; }
        }
        return out;
    }

    private static String verPre(String v) {
        if (v == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\\d+(?:\\.\\d+)?(?:\\.\\d+)?-([0-9A-Za-z.\\-]+)").matcher(v);
        return m.find() ? m.group(1).toLowerCase() : "";
    }

    /** semver 式比较：先比主版本，同版本时预发布版（-beta/-rc）小于正式版。 */
    static int compareVer(String a, String b) {
        int[] x = verNums(a), y = verNums(b);
        for (int i = 0; i < 3; i++) {
            int xi = i < x.length ? x[i] : 0;
            int yi = i < y.length ? y[i] : 0;
            if (xi != yi) return xi < yi ? -1 : 1;
        }
        String px = verPre(a), py = verPre(b);
        boolean bx = !px.isEmpty(), by = !py.isEmpty();
        if (bx != by) return bx ? -1 : 1;
        if (!bx) return 0;
        String[] xs = px.split("\\."), ys = py.split("\\.");
        for (int i = 0; i < Math.max(xs.length, ys.length); i++) {
            String xi = i < xs.length ? xs[i] : "";
            String yi = i < ys.length ? ys[i] : "";
            boolean xn = xi.matches("\\d+"), yn = yi.matches("\\d+");
            if (xn && yn) {
                int c = Integer.compare(Integer.parseInt(xi), Integer.parseInt(yi));
                if (c != 0) return c;
            } else {
                int c = xi.compareTo(yi);
                if (c != 0) return c < 0 ? -1 : 1;
            }
        }
        return 0;
    }

    // ---------- 9.2 后台组件（脚本）版本提醒 ----------
    static String bundledScriptVersion(Context c) {
        try {
            java.io.InputStream in = c.getAssets().open("game-auto.sh");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("SCRIPT_VERSION=")) {
                    r.close();
                    return line.substring("SCRIPT_VERSION=".length()).trim().replace("\"", "");
                }
            }
            r.close();
        } catch (Exception ignored) {}
        return "";
    }

    static String scriptNotice(Context c) {
        String bundled = bundledScriptVersion(c);
        String installed = scriptVersion(c);
        if (bundled.isEmpty() || installed.isEmpty()) return "";
        if (compareVer(bundled, installed) > 0) {
            return "后台组件有新版本 v" + bundled + "（当前 v" + installed + "）· 点「安装 / 更新后台组件」";
        }
        return "";
    }

    static void notifyScriptIfNeeded(Context c) {
        String bundled = bundledScriptVersion(c);
        String installed = scriptVersion(c);
        if (bundled.isEmpty() || installed.isEmpty()) return;
        if (compareVer(bundled, installed) <= 0) return;
        String notified = p(c).getString("scriptNotified", "");
        if (!bundled.equals(notified)) {
            notifyGuard(c, "后台组件有更新", "脚本 v" + bundled + "（当前 v" + installed + "），去点一次「安装 / 更新后台组件」");
            p(c).edit().putString("scriptNotified", bundled).commit();
        }
    }

    static final String NETPROXY_RELEASES_LATEST = "https://github.com/NetProxy-Project/NetProxy-KernelSU/releases/latest";

    static String netproxyLatestTag() {
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(NETPROXY_RELEASES_LATEST).openConnection();
            hc.setInstanceFollowRedirects(true);
            hc.setConnectTimeout(10000);
            hc.setReadTimeout(15000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            hc.getResponseCode();
            String u = hc.getURL().toString();
            hc.disconnect();
            int i = u.indexOf("/tag/");
            if (i >= 0) return u.substring(i + 5).trim();
        } catch (Exception ignored) {}
        return "";
    }

    static String netproxyModuleZip(String tag) {
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(
                    "https://github.com/NetProxy-Project/NetProxy-KernelSU/releases/expanded_assets/" + tag).openConnection();
            hc.setConnectTimeout(10000);
            hc.setReadTimeout(15000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            hc.setRequestProperty("User-Agent", "Mozilla/5.0");
            String html = readAll(hc.getInputStream());
            hc.disconnect();
            String key = "/NetProxy-Project/NetProxy-KernelSU/releases/download/";
            int i = html.indexOf(key);
            while (i >= 0) {
                int e = html.indexOf('"', i);
                if (e > i) {
                    String path = html.substring(i, e);
                    if (path.endsWith(".zip") && path.contains("netproxy-")) return "https://github.com" + path;
                }
                i = html.indexOf(key, i + 1);
            }
        } catch (Exception ignored) {}
        return "";
    }

    /** 一键更新 NetProxy 模块（内含 sing-box 内核）。返回执行结果。 */
    static String updateNetProxyModule(Context c) {
        String tag = netproxyLatestTag();
        if (tag.isEmpty()) return "更新失败：查不到 NetProxy 最新版本";
        String zipUrl = netproxyModuleZip(tag);
        if (zipUrl.isEmpty()) return "更新失败：没找到 NetProxy " + tag + " 的模块包";
        String name = zipUrl.substring(zipUrl.lastIndexOf('/') + 1);
        java.io.File dir = new java.io.File("/sdcard/Download/FeiyuNetProxy");
        if (!dir.exists()) dir.mkdirs();
        java.io.File out = new java.io.File(dir, name);
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(zipUrl).openConnection();
            hc.setInstanceFollowRedirects(true);
            hc.setConnectTimeout(15000);
            hc.setReadTimeout(60000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            int code = hc.getResponseCode();
            if (code >= 400) return "更新失败：下载 HTTP " + code;
            java.io.InputStream in = hc.getInputStream();
            java.io.FileOutputStream fo = new java.io.FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n; long total = 0;
            while ((n = in.read(buf)) > 0) { fo.write(buf, 0, n); total += n; }
            fo.close(); in.close();
            String len = hc.getHeaderField("Content-Length");
            hc.disconnect();
            if (total < 100000) return "更新失败：模块包不完整（" + total + " 字节）";
            String path = out.getAbsolutePath();
            String magisk = root("command -v magisk 2>/dev/null").trim();
            String ksud = root("command -v ksud 2>/dev/null").trim();
            String res;
            if (!magisk.isEmpty()) {
                res = root("magisk --install-module '" + path + "' 2>&1");
            } else if (!ksud.isEmpty()) {
                res = root("ksud module install '" + path + "' 2>&1");
            } else {
                return "模块已下载到 " + path + "，但没找到 Magisk 或 KernelSU，请手动在管理器里安装";
            }
            res = res == null ? "" : res.trim();
            p(c).edit().putString("kernelNotice", "").commit();
            return "NetProxy " + tag + " 已安装（" + name + "）。" + (res.isEmpty() ? "" : " " + res.replace("\n", " ")) + " 重启生效后可再检查内核版本。";
        } catch (Exception e) {
            return "更新失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /** NetProxy 用的是 sing-box reF1nd 分支，别拿官方 SagerNet/sing-box 的 tag 误报。 */
    static String checkForkKernel(Context c, String cur, boolean notify) {
        try {
            HttpURLConnection hc = (HttpURLConnection) new URL(
                    "https://raw.githubusercontent.com/NetProxy-Project/NetProxy/main/docs/changelog.md").openConnection();
            hc.setConnectTimeout(8000);
            hc.setReadTimeout(12000);
            hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
            int code = hc.getResponseCode();
            String body = readAll(code >= 400 ? hc.getErrorStream() : hc.getInputStream());
            hc.disconnect();
            if (code >= 400) return "检查失败：HTTP " + code;
            String moduleVer = "";
            String forkKernel = "";
            String[] lines = body.split("\\n");
            for (String line : lines) {
                String t = line.trim();
                if (moduleVer.isEmpty() && t.startsWith("## 版本 ")) {
                    moduleVer = t.substring("## 版本 ".length()).trim();
                }
                int si = t.indexOf("sing-box");
                if (forkKernel.isEmpty() && si >= 0 && t.indexOf('`') >= 0) {
                    int a = t.indexOf('`', si);
                    int b = t.indexOf('`', a + 1);
                    if (a >= 0 && b > a) {
                        String cand = cleanKernel(t.substring(a + 1, b));
                        if (!cand.isEmpty()) forkKernel = cand;
                    }
                }
                if (!moduleVer.isEmpty() && !forkKernel.isEmpty()) break;
            }
            if (forkKernel.isEmpty()) return "检查失败：更新日志里没找到内核版本";
            String latest = forkKernel;
            p(c).edit().putString("kernelLatest", latest).putString("kernelCurrent", cur).commit();
            boolean newer = compareVer(latest, cur) > 0;
            if (newer) {
                String notice = "内核有新版 " + latest + "（NetProxy " + moduleVer + "）";
                p(c).edit().putString("kernelNotice", notice).commit();
                String notified = p(c).getString("kernelNotified", "");
                if (notify && !latest.equals(notified)) {
                    notifyGuard(c, "代理内核有更新", "已有 " + latest + "，当前 " + cur);
                    p(c).edit().putString("kernelNotified", latest).commit();
                }
                return notice;
            }
            p(c).edit().putString("kernelNotice", "").commit();
            if (compareVer(cur, latest) > 0)
                return "当前内核比 NetProxy 最新版还新（" + cur + "），无需更新";
            return "内核已是最新（NetProxy " + (moduleVer.isEmpty() ? "" : moduleVer + " · ") + latest + "）";
        } catch (Exception e) {
            return "检查失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /** 检查内核是否有新版；notify=true 且首次发现该版本时发通知。返回给界面/用户看的说明。 */
    static String checkKernelUpdate(Context c, boolean notify) {
        String cur = cleanKernel(new NetProxyCore().kernelVersion());
        p(c).edit().putString("kernelCheckedAt", String.valueOf(System.currentTimeMillis())).commit();
        if (cur.isEmpty()) return "读不到当前内核版本（NetProxy 未运行或找不到内核）";
        String low = cur.toLowerCase();
        if (low.contains("ref1nd")) return checkForkKernel(c, cur, notify);
        String repo = (low.contains("mihomo") || low.contains("meta")) ? "MetaCubeX/mihomo" : "SagerNet/sing-box";
        try {
            String tag = "";
            String cache = p(c).getString("kernelCacheJson", "");
            String etag = p(c).getString("kernelEtag", "");
            String body = "";
            int code = -1;
            try {
                HttpURLConnection hc = (HttpURLConnection) new URL(
                        "https://api.github.com/repos/" + repo + "/releases/latest").openConnection();
                hc.setConnectTimeout(8000);
                hc.setReadTimeout(12000);
                hc.setRequestProperty("User-Agent", "FeiyuNetProxy");
                hc.setRequestProperty("Accept", "application/vnd.github+json");
                if (!etag.isEmpty()) hc.setRequestProperty("If-None-Match", etag);
                code = hc.getResponseCode();
                body = readAll(code >= 400 ? hc.getErrorStream() : hc.getInputStream());
                String newEtag = hc.getHeaderField("ETag");
                hc.disconnect();
                if (code == 304 && !cache.isEmpty()) {
                    tag = new JSONObject(cache).optString("tag_name", "");
                } else if (code == 200) {
                    JSONObject j = new JSONObject(body);
                    tag = j.optString("tag_name", "").trim();
                    p(c).edit().putString("kernelCacheJson", body)
                            .putString("kernelEtag", newEtag == null ? "" : newEtag).commit();
                }
            } catch (Exception e) {
                code = -1;
            }
            if (tag.isEmpty() && (code == 403 || code == 429 || code >= 500 || code == -1)) {
                ReleaseInfo atom = fetchAtomRelease(c, repo);
                if (atom != null && !atom.tag.isEmpty()) tag = atom.tag;
            }
            if (tag.isEmpty() && (code == 403 || code == 429) && !cache.isEmpty()) {
                tag = new JSONObject(cache).optString("tag_name", "").trim();
            }
            if (tag.isEmpty()) {
                if (code == 403 || code == 429)
                    return "检查失败：HTTP " + code + "（GitHub API 限流，稍后再试）";
                return "检查失败：HTTP " + code;
            }
            p(c).edit().putString("kernelLatest", tag).putString("kernelCurrent", cur).commit();
            boolean newer = compareVer(tag, cur) > 0;
            if (newer) {
                String notice = "内核有新版 " + tag + "（当前 " + cur + "）";
                p(c).edit().putString("kernelNotice", notice).commit();
                String notified = p(c).getString("kernelNotified", "");
                if (notify && !tag.equals(notified)) {
                    notifyGuard(c, "代理内核有更新", "已有 " + tag + "，当前 " + cur);
                    p(c).edit().putString("kernelNotified", tag).commit();
                }
                return notice;
            }
            p(c).edit().putString("kernelNotice", "").commit();
            int cmp = compareVer(cur, tag);
            if (cmp > 0) return "当前内核比最新发布还新（" + cur + "），无需更新";
            return "内核已是最新（" + tag + "）";
        } catch (Exception e) {
            return "检查失败：" + e.getMessage();
        }
    }

    // ---------- 10. AI 记忆 ----------
    static String aiMemory(Context c) {
        return c.getSharedPreferences("ai", Context.MODE_PRIVATE).getString("memory", "");
    }

    static void setAiMemory(Context c, String mem) {
        c.getSharedPreferences("ai", Context.MODE_PRIVATE).edit().putString("memory", mem).apply();
    }

    // ---------- 11. 定时规则 ----------
    static String schedules(Context c) {
        return p(c).getString("schedules", "[]");
    }

    static void setSchedules(Context c, String json) {
        p(c).edit().putString("schedules", json).commit();
    }

    /** 每轮刷新调用：执行到点的一次性定时动作，返回执行的描述或空。 */
    static String runDueSchedules(Context c) {
        try {
            JSONArray arr = new JSONArray(schedules(c));
            JSONArray keep = new JSONArray();
            String now = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            StringBuilder done = new StringBuilder();
            NetProxyCore core = new NetProxyCore();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String at = o.optString("at", "");
                String action = o.optString("action", "");
                if (!at.equals(now)) { keep.put(o); continue; }
                String r = "";
                try {
                    if ("proxy_on".equals(action)) r = core.setProxyEnabled(true);
                    else if ("proxy_off".equals(action)) r = core.setProxyEnabled(false);
                    else if ("game_on".equals(action)) r = core.setGameMode(true);
                    else if ("game_off".equals(action)) r = core.setGameMode(false);
                    else r = "未知动作";
                } catch (Exception e) { r = "执行失败：" + e.getMessage(); }
                done.append(action).append("→").append(r).append("；");
            }
            setSchedules(c, keep.toString());
            return done.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // ---------- 12. 分应用直连 ----------
    static String directApps(Context c) {
        try {
            String raw = root("cat " + SING + " 2>/dev/null");
            if (raw.isEmpty()) return "";
            JSONObject sj = new JSONObject(raw);
            JSONArray rules = sj.optJSONObject("route") != null ? sj.optJSONObject("route").optJSONArray("rules") : null;
            if (rules == null) return "";
            for (int i = 0; i < rules.length(); i++) {
                JSONObject r = rules.optJSONObject(i);
                if (r == null) continue;
                if ("direct".equals(r.optString("outbound", "")) && r.optJSONArray("package_name") != null) {
                    return r.optJSONArray("package_name").toString();
                }
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    static String editDirectApps(Context c, String[] pkgs, boolean add) {
        try {
            String raw = root("cat " + SING + " 2>/dev/null");
            if (raw.isEmpty()) return "读不到 sing-box 配置";
            JSONObject sj = new JSONObject(raw);
            JSONObject route = sj.optJSONObject("route");
            if (route == null) return "配置里没有 route 段";
            JSONArray rules = route.optJSONArray("rules");
            if (rules == null) { rules = new JSONArray(); route.put("rules", rules); }
            JSONObject target = null;
            for (int i = 0; i < rules.length(); i++) {
                JSONObject r = rules.optJSONObject(i);
                if (r != null && "direct".equals(r.optString("outbound", "")) && r.optJSONArray("package_name") != null) { target = r; break; }
            }
            if (target == null) {
                target = new JSONObject();
                target.put("outbound", "direct");
                target.put("package_name", new JSONArray());
                // 放在最前，优先于其他规则
                JSONArray nr = new JSONArray();
                nr.put(target);
                for (int i = 0; i < rules.length(); i++) nr.put(rules.opt(i));
                route.put("rules", nr);
            }
            JSONArray arr = target.getJSONArray("package_name");
            StringBuilder sb = new StringBuilder();
            int changed = 0;
            for (String pkg : pkgs) {
                if (pkg == null || pkg.trim().isEmpty()) continue;
                pkg = pkg.trim();
                boolean has = false;
                int idx = -1;
                for (int i = 0; i < arr.length(); i++) if (pkg.equals(arr.optString(i))) { has = true; idx = i; break; }
                if (add && !has) { arr.put(pkg); changed++; }
                if (!add && has) { arr.remove(idx); changed++; }
            }
            if (changed == 0) return "没有变化";
            Ops.txSnapshot("direct-apps");
            root("cp -p " + SING + " " + SING + ".bak 2>/dev/null");
            if (!writeFile(SING, sj.toString())) return "写入失败";
            NetProxyCore core = new NetProxyCore();
            String r = "";
            try { r = core.restartService(); } catch (Exception e) { r = "重启失败：" + e.getMessage(); }
            return (add ? "已加入直连：" : "已移出直连：") + changed + " 个；" + r;
        } catch (Exception e) {
            return "修改失败：" + e.getMessage();
        }
    }

    // ---------- 13. 开发者模式 ----------
    static boolean devMode(Context c) {
        return p(c).getBoolean("devMode", false);
    }

    static void setDevMode(Context c, boolean on) {
        p(c).edit().putBoolean("devMode", on).commit();
    }

    static String readNet() {
        return root("cat " + NET + " 2>/dev/null");
    }

    static String readSing() {
        return root("cat " + SING + " 2>/dev/null");
    }

    /** 写回配置文件：先备份 .bak，再原子写入，然后重启 NetProxy。 */
    static String writeConfig(String which, String content) {
        try {
            String path = "net".equals(which) ? NET : SING;
            if (content == null || content.trim().isEmpty()) return "内容为空，没有写入";
            // 校验 JSON，避免写坏配置
            if (content.trim().startsWith("{")) {
                new JSONObject(content);
            } else if (content.trim().startsWith("[")) {
                new JSONArray(content);
            }
            Ops.txSnapshot("edit-config");
            root("cp -p " + path + " " + path + ".bak 2>/dev/null");
            if (!writeFile(path, content)) return "写入失败";
            NetProxyCore core = new NetProxyCore();
            String r;
            try { r = core.restartService(); } catch (Exception e) { r = "重启失败：" + e.getMessage(); }
            return "已写入并备份 .bak；" + r;
        } catch (Exception e) {
            return "写入失败：" + e.getMessage();
        }
    }

    static void clearDelays(Context c) {
        p(c).edit().remove("delayHist").commit();
        root("rm -f /data/adb/netproxy-delay-hist");
    }

    static void clearSchedules(Context c) {
        p(c).edit().remove("schedules").commit();
    }

    // ---------- 14. 设置导出 / 导入 ----------
    static String exportSettings(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("type", "FeiyuNetProxySettings");
            o.put("version", 1);
            o.put("rulesText", rulesText(c));
            o.put("schedules", schedules(c));
            o.put("aiMemory", aiMemory(c));
            o.put("devMode", devMode(c));
            o.put("updateRepo", p(c).getString("updateRepo", ""));
            o.put("autoDetect", Prefs.autoDetect(c));
            o.put("autoNode", Prefs.autoNode(c));
            o.put("logging", Prefs.logging(c));
            o.put("aiLogs", Prefs.aiLogs(c));
            o.put("aiSelfRepair", Prefs.aiSelfRepair(c));
            File dir = new File(DIR);
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "netproxy-settings.json");
            FileOutputStream out = new FileOutputStream(f);
            out.write(o.toString(2).getBytes(StandardCharsets.UTF_8));
            out.close();
            return "设置已导出到 " + f.getAbsolutePath();
        } catch (Exception e) {
            return "导出失败：" + e.getMessage();
        }
    }

    static void autoBackup(Context c) {
        try {
            String day = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
            if (day.equals(p(c).getString("lastAutoBackup", ""))) return;
            exportSettings(c);
            File src = new File(DIR, "netproxy-settings.json");
            File bdir = new File(DIR, "auto-backup");
            if (!bdir.exists()) bdir.mkdirs();
            File dst = new File(bdir, "netproxy-settings-" + day + ".json");
            FileInputStream in = new FileInputStream(src);
            FileOutputStream out = new FileOutputStream(dst);
            byte[] buf = new byte[4096]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close(); out.close();
            p(c).edit().putString("lastAutoBackup", day).commit();
            File[] fs = bdir.listFiles();
            if (fs != null && fs.length > 7) {
                java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
                    public int compare(File a, File b) { return a.getName().compareTo(b.getName()); }
                });
                for (int i = 0; i < fs.length - 7; i++) fs[i].delete();
            }
        } catch (Exception ignored) {}
    }

    static String importSettings(Context c) {
        try {
            File f = new File(DIR, "netproxy-settings.json");
            File old = new File(DIR_OLD, "netproxy-settings.json");
            if (!f.exists() && old.exists()) f = old;
            if (!f.exists()) return "没找到 " + f.getAbsolutePath();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            JSONObject o = new JSONObject(sb.toString());
            if (o.has("rulesText")) saveRules(c, o.optString("rulesText"));
            if (o.has("schedules")) setSchedules(c, o.optString("schedules", "[]"));
            if (o.has("aiMemory")) setAiMemory(c, o.optString("aiMemory", ""));
            setDevMode(c, o.optBoolean("devMode", false));
            p(c).edit().putString("updateRepo", o.optString("updateRepo", "")).commit();
            if (o.has("autoDetect")) Prefs.setAutoDetect(c, o.optBoolean("autoDetect", true));
            if (o.has("autoNode")) Prefs.setAutoNode(c, o.optBoolean("autoNode", true));
            if (o.has("logging")) Prefs.setLogging(c, o.optBoolean("logging", true));
            if (o.has("aiLogs")) Prefs.setAiLogs(c, o.optBoolean("aiLogs", true));
            if (o.has("aiSelfRepair")) Prefs.setAiSelfRepair(c, o.optBoolean("aiSelfRepair", true));
            return "设置已导入";
        } catch (Exception e) {
            return "导入失败：" + e.getMessage();
        }
    }

    static String addGamePackage(Context c, String pkg) {
        if (pkg == null || !pkg.matches("[A-Za-z0-9._]+")) return "包名格式不对";
        String out = root("f=/data/adb/game-mode-games.txt; touch \"$f\"; if grep -qxF '" + pkg + "' \"$f\"; then echo exists; else echo '" + pkg + "' >> \"$f\"; echo added; fi");
        return out.contains("added") ? "已加入游戏列表：" + pkg : (out.contains("exists") ? "已在游戏列表：" + pkg : "写入失败");
    }

    static String removeGamePackage(Context c, String pkg) {
        if (pkg == null || !pkg.matches("[A-Za-z0-9._]+")) return "包名格式不对";
        String out = root("f=/data/adb/game-mode-games.txt; if [ -f \"$f\" ]; then grep -vxF '" + pkg + "' \"$f\" > \"$f.tmp\"; mv \"$f.tmp\" \"$f\"; echo removed; else echo none; fi");
        return out.contains("removed") ? "已移出游戏列表：" + pkg : "没有这个包名";
    }
}
