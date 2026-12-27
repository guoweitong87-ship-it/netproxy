package com.feiyu.netproxy;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** OpenAI-compatible chat client used by the whale-girl butler. */
public final class AiManager {
    private final SharedPreferences prefs;

    public AiManager(Context context) {
        prefs = context.getSharedPreferences("ai", Context.MODE_PRIVATE);
    }

    public String getBaseUrl() {
        return prefs.getString("baseUrl", "https://api.deepseek.com");
    }

    public String getModel() {
        return prefs.getString("model", "deepseek-reasoner");
    }

    public String getApiKey() {
        return prefs.getString("apiKey", "");
    }

    public void save(String baseUrl, String model, String apiKey) {
        prefs.edit().putString("baseUrl", baseUrl.trim()).putString("model", model.trim())
                .putString("apiKey", apiKey.trim()).apply();
    }

    public String chat(JSONArray messages) throws Exception {
        JSONObject msg = chatMessage(messages, null);
        String content = msg.isNull("content") ? "" : msg.optString("content", "");
        return content == null ? "" : content;
    }

    /** 发送对话（可带 tools 原生函数定义），返回 choices[0].message。 */
    public JSONObject chatMessage(JSONArray messages, JSONArray tools) throws Exception {
        try { return chatMessageOnce(messages, tools); }
        catch (java.io.IOException e) {
            try { Thread.sleep(800); } catch (InterruptedException ignored) {}
            return chatMessageOnce(messages, tools);
        }
    }

    private JSONObject chatMessageOnce(JSONArray messages, JSONArray tools) throws Exception {
        String key = getApiKey();
        if (key.isEmpty()) throw new Exception("还没配置 API Key，点右上角「设置」");
        String base = getBaseUrl();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (base.isEmpty()) base = "https://api.deepseek.com";
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/chat/completions").openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(120000);
        c.setRequestMethod("POST");
        c.setRequestProperty("Authorization", "Bearer " + key);
        c.setRequestProperty("Content-Type", "application/json");
        c.setDoOutput(true);
        JSONObject body = new JSONObject();
        String model = getModel().isEmpty() ? "deepseek-reasoner" : getModel();
        body.put("model", model);
        body.put("messages", messages);
        String lowerModel = model.toLowerCase(java.util.Locale.US);
        if (!lowerModel.contains("reasoner") && !lowerModel.contains("r1") && !lowerModel.contains("o1") && !lowerModel.contains("o3") && !lowerModel.contains("o4")) {
            body.put("temperature", 0.4);
        }
        body.put("max_tokens", 4096);
        body.put("stream", false);
        if (tools != null && tools.length() > 0) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }
        OutputStream os = c.getOutputStream();
        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        os.close();
        int code = c.getResponseCode();
        java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        StringBuilder sb = new StringBuilder();
        if (in != null) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
        }
        c.disconnect();
        JSONObject raw = new JSONObject(sb.toString());
        if (code >= 400) {
            String msg = raw.optString("message", "");
            if (msg.isEmpty() && raw.has("error")) msg = raw.getJSONObject("error").optString("message", "");
            throw new Exception(msg.isEmpty() ? "API HTTP " + code : msg);
        }
        JSONArray choices = raw.optJSONArray("choices");
        if (choices == null || choices.length() == 0) throw new Exception("API 没有返回内容");
        JSONObject msg = choices.getJSONObject(0).optJSONObject("message");
        if (msg == null) throw new Exception("API 没有返回内容");
        // content 可能为空（工具调用）；纯文本使用时再判断
        if (!msg.has("tool_calls") || msg.optJSONArray("tool_calls") == null
                || msg.optJSONArray("tool_calls").length() == 0) {
            String content = msg.isNull("content") ? "" : msg.optString("content", "");
            if (content == null || content.trim().isEmpty()) {
                throw new Exception("模型返回为空（可能只给了思考内容），请重试或换模型");
            }
        }
        return msg;
    }


    /** 回调：模型流式返回的文本增量（content / reasoning 可为空）。 */
    public interface StreamCb { void onDelta(String content, String reasoning); }

    /** 流式对话：聚合 SSE 的 content 与 tool_calls，返回完整 message JSON。 */
    public JSONObject chatMessageStream(JSONArray messages, JSONArray tools, StreamCb cb) throws Exception {
        String key = getApiKey();
        if (key.isEmpty()) throw new Exception("还没配置 API Key，点右上角「设置」");
        String base = getBaseUrl();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        if (base.isEmpty()) base = "https://api.deepseek.com";
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/chat/completions").openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(120000);
        c.setRequestMethod("POST");
        c.setRequestProperty("Authorization", "Bearer " + key);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Accept", "text/event-stream");
        c.setDoOutput(true);
        JSONObject body = new JSONObject();
        String model = getModel().isEmpty() ? "deepseek-reasoner" : getModel();
        body.put("model", model);
        body.put("messages", messages);
        String lowerModel = model.toLowerCase(java.util.Locale.US);
        if (!lowerModel.contains("reasoner") && !lowerModel.contains("r1") && !lowerModel.contains("o1") && !lowerModel.contains("o3") && !lowerModel.contains("o4")) {
            body.put("temperature", 0.4);
        }
        body.put("max_tokens", 4096);
        body.put("stream", true);
        if (tools != null && tools.length() > 0) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }
        OutputStream os = c.getOutputStream();
        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        os.close();
        int code = c.getResponseCode();
        if (code >= 400) {
            java.io.InputStream err = c.getErrorStream();
            StringBuilder eb = new StringBuilder();
            if (err != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(err, StandardCharsets.UTF_8));
                String l; while ((l = r.readLine()) != null) eb.append(l);
                r.close();
            }
            c.disconnect();
            String msg = "";
            try { msg = new JSONObject(eb.toString()).optJSONObject("error").optString("message", ""); } catch (Exception ignored) {}
            throw new Exception(msg.isEmpty() ? "API HTTP " + code : msg);
        }
        StringBuilder content = new StringBuilder();
        java.util.TreeMap<Integer, String[]> toolParts = new java.util.TreeMap<Integer, String[]>();
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
        String line;
        while ((line = r.readLine()) != null) {
            if (!line.startsWith("data:")) continue;
            String payload = line.substring(5).trim();
            if (payload.isEmpty() || "[DONE]".equals(payload)) continue;
            try {
                JSONObject o = new JSONObject(payload);
                JSONArray ch = o.optJSONArray("choices");
                if (ch == null || ch.length() == 0) continue;
                JSONObject delta = ch.getJSONObject(0).optJSONObject("delta");
                if (delta == null) continue;
                String d = delta.isNull("content") ? "" : delta.optString("content", "");
                String rc = delta.isNull("reasoning_content") ? "" : delta.optString("reasoning_content", "");
                if (!d.isEmpty()) { content.append(d); if (cb != null) cb.onDelta(d, rc); }
                else if (!rc.isEmpty() && cb != null) cb.onDelta("", rc);
                JSONArray tcs = delta.optJSONArray("tool_calls");
                if (tcs != null) {
                    for (int i = 0; i < tcs.length(); i++) {
                        JSONObject tc = tcs.optJSONObject(i);
                        if (tc == null) continue;
                        int idx = tc.optInt("index", i);
                        String[] part = toolParts.get(idx);
                        if (part == null) { part = new String[] { "", "", "" }; toolParts.put(idx, part); }
                        String id = tc.isNull("id") ? "" : tc.optString("id", "");
                        if (!id.isEmpty()) part[0] = id;
                        JSONObject fn = tc.optJSONObject("function");
                        if (fn != null) {
                            String nm = fn.isNull("name") ? "" : fn.optString("name", "");
                            if (!nm.isEmpty()) part[1] += nm;
                            String ar = fn.isNull("arguments") ? "" : fn.optString("arguments", "");
                            if (!ar.isEmpty()) part[2] += ar;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        r.close();
        c.disconnect();
        JSONObject msg = new JSONObject();
        msg.put("role", "assistant");
        msg.put("content", content.toString());
        if (!toolParts.isEmpty()) {
            JSONArray tcs = new JSONArray();
            for (java.util.Map.Entry<Integer, String[]> e : toolParts.entrySet()) {
                String[] p = e.getValue();
                JSONObject tc = new JSONObject();
                tc.put("id", p[0].isEmpty() ? ("call_" + e.getKey()) : p[0]);
                tc.put("type", "function");
                JSONObject fn = new JSONObject();
                fn.put("name", p[1]);
                fn.put("arguments", p[2]);
                tc.put("function", fn);
                tcs.put(tc);
            }
            msg.put("tool_calls", tcs);
        }
        if (content.toString().trim().isEmpty() && toolParts.isEmpty()) {
            throw new Exception("模型返回为空（可能只给了思考内容），请重试或换模型");
        }
        return msg;
    }

    /** 从 /models 拉取可用模型列表（OpenAI 兼容接口）。 */
    public static java.util.List<String> fetchModels(String baseUrl, String apiKey) throws Exception {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (baseUrl == null || baseUrl.trim().isEmpty() || apiKey == null || apiKey.trim().isEmpty())
            throw new Exception("先填接口地址与 API Key");
        String base = baseUrl.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/models").openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        c.setRequestMethod("GET");
        c.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
        int code = c.getResponseCode();
        java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        StringBuilder sb = new StringBuilder();
        if (in != null) {
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
        }
        c.disconnect();
        if (code >= 400) throw new Exception("HTTP " + code);
        JSONObject raw = new JSONObject(sb.toString());
        JSONArray data = raw.optJSONArray("data");
        if (data != null) {
            for (int i = 0; i < data.length(); i++) {
                JSONObject m = data.optJSONObject(i);
                if (m == null) continue;
                String id = m.optString("id", m.optString("name", ""));
                if (!id.isEmpty() && !out.contains(id)) out.add(id);
            }
        }
        java.util.Collections.sort(out);
        return out;
    }
}
