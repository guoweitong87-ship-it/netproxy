package com.feiyu.netproxy;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/** 角色卡：按管家模型自动选，也可手动指定。 */
final class Characters {
    private Characters() {}

    static final String[] KEYS = {"auto", "whale", "deepseek", "gpt", "claude", "gemini", "qwen", "glm", "kimi", "minimax", "stepfun", "grok"};
    static final String[] NAMES = {"跟随模型", "鲸鱼娘", "DeepSeek", "GPT", "Claude", "Gemini", "Qwen", "GLM", "Kimi", "MiniMax", "StepFun", "Grok"};

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("theme", Context.MODE_PRIVATE);
    }

    static String key(Context c) {
        return p(c).getString("character", "auto");
    }

    static void setKey(Context c, String k) {
        p(c).edit().putString("character", k).commit();
    }

    static int resFor(String k) {
        if ("deepseek".equals(k)) return R.drawable.char_deepseek;
        if ("gpt".equals(k)) return R.drawable.char_gpt;
        if ("claude".equals(k)) return R.drawable.char_claude;
        if ("gemini".equals(k)) return R.drawable.char_gemini;
        if ("qwen".equals(k)) return R.drawable.char_qwen;
        if ("glm".equals(k)) return R.drawable.char_glm;
        if ("kimi".equals(k)) return R.drawable.char_kimi;
        if ("minimax".equals(k)) return R.drawable.char_minimax;
        if ("stepfun".equals(k)) return R.drawable.char_stepfun;
        if ("grok".equals(k)) return R.drawable.char_grok;
        return R.drawable.whale_girl;
    }

    /** 从模型名猜对应角色；认不出就回鲸鱼娘。 */
    static String modelKey(String model) {
        String m = model == null ? "" : model.trim().toLowerCase(Locale.US);
        if (m.isEmpty()) return "whale";
        if (m.contains("deepseek") || m.contains("deep-seek") || m.contains("ds-") || m.contains("ds_")
                || m.startsWith("ds") || m.startsWith("df") || m.contains("r1")) return "deepseek";
        if (m.contains("claude") || m.contains("anthropic") || m.contains("sonnet") || m.contains("opus")
                || m.contains("haiku") || m.startsWith("cl") || m.startsWith("cld")) return "claude";
        if (m.contains("grok") || m.contains("xai")) return "grok";
        if (m.contains("gemini") || m.contains("google") || m.startsWith("gem") || m.startsWith("gmn")) return "gemini";
        if (m.contains("qwen") || m.contains("tongyi") || m.contains("qwq") || m.contains("dashscope")
                || m.startsWith("qw") || m.startsWith("ty")) return "qwen";
        if (m.contains("glm") || m.contains("chatglm") || m.contains("zhipu") || m.startsWith("zp")) return "glm";
        if (m.contains("kimi") || m.contains("moonshot") || m.startsWith("km") || m.startsWith("ms-")) return "kimi";
        if (m.contains("minimax") || m.contains("abab") || m.contains("mm-") || m.startsWith("mm")) return "minimax";
        if (m.contains("step") || m.contains("jieyue")) return "stepfun";
        if (m.contains("gpt") || m.contains("openai") || m.contains("chatgpt") || m.startsWith("o1")
                || m.startsWith("o3") || m.startsWith("o4") || m.startsWith("o5")) return "gpt";
        return "whale";
    }

    static int resolve(Context c) {
        String k = key(c);
        if (!"auto".equals(k)) return resFor(k);
        return resFor(modelKey(new AiManager(c).getModel()));
    }

    static String currentKey(Context c) {
        String k = key(c);
        if (!"auto".equals(k)) return k;
        return modelKey(new AiManager(c).getModel());
    }

    /** Q 版管家头像（圆形），按同一个角色 key 取。 */
    static int avatarFor(String k) {
        if ("deepseek".equals(k)) return R.drawable.avatar_char_deepseek;
        if ("gpt".equals(k)) return R.drawable.avatar_char_gpt;
        if ("claude".equals(k)) return R.drawable.avatar_char_claude;
        if ("gemini".equals(k)) return R.drawable.avatar_char_gemini;
        if ("qwen".equals(k)) return R.drawable.avatar_char_qwen;
        if ("glm".equals(k)) return R.drawable.avatar_char_glm;
        if ("kimi".equals(k)) return R.drawable.avatar_char_kimi;
        if ("minimax".equals(k)) return R.drawable.avatar_char_minimax;
        if ("stepfun".equals(k)) return R.drawable.avatar_char_stepfun;
        if ("grok".equals(k)) return R.drawable.avatar_char_grok;
        return R.drawable.avatar_dafeiyu;
    }

    static int resolveAvatar(Context c) {
        String k = key(c);
        if (!"auto".equals(k)) return avatarFor(k);
        return avatarFor(modelKey(new AiManager(c).getModel()));
    }

    /** 社区爱称（站内角色百科的称呼）。与 KEYS 对齐。 */
    static final String[] NICKNAMES = {"大肥鱼", "大肥鱼", "大肥鱼", "白龙娘", "克大小姐", "哈基米", "千问大小姐", "清言娘", "月之暗面娘", "海螺少女", "阶跃娘", "小G娘"};

    static int indexOfKey(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return 1;
    }

    static String nicknameFor(String key) {
        return NICKNAMES[indexOfKey(key)];
    }

    static String nickname(Context c) {
        return nicknameFor(currentKey(c));
    }

    /** 展示名：社区爱称（官方/模型名）。 */
    static String displayFor(String key) {
        if ("gpt".equals(key)) return "白龙娘（GPT）";
        if ("claude".equals(key)) return "克大小姐（Claude）";
        if ("gemini".equals(key)) return "哈基米（Gemini）";
        if ("qwen".equals(key)) return "千问大小姐（Qwen）";
        if ("glm".equals(key)) return "清言娘（GLM）";
        if ("kimi".equals(key)) return "月之暗面娘（Kimi）";
        if ("minimax".equals(key)) return "海螺少女（MiniMax）";
        if ("stepfun".equals(key)) return "阶跃娘（StepFun）";
        if ("grok".equals(key)) return "小G娘（Grok）";
        return "大肥鱼（鲸鱼娘）";
    }

    static String display(Context c) {
        return displayFor(currentKey(c));
    }
}
