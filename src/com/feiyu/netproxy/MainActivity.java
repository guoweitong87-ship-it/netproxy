package com.feiyu.netproxy;

import android.app.Activity;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Map<String, String> pretty = new HashMap<String, String>() {{
        put("com.roblox.client", "Roblox");
        put("com.gaijingames.wtm", "War Thunder Mobile");
    }};

    private PagerLayout pager;
    private MorePage morePage;
    private ChatPage chatPage;
    private LogPage logPage;
    private TextView txtKernelNotice;
    private TextView txtVersions, txtHeroSub, txtHeroTitle;
    private TextView pillStatus, txtUpdated, txtService, txtExit, txtDaemon, txtPaused,
            txtForeground, txtGameState, txtGameCount, txtOutput, txtMood, txtCredit, txtGameHint, txtRoot, txtLang;
    private Switch switchLog;
    private ImageView whaleGirl;
    private Switch switchGame, switchAutoDetect, switchAutoNode, switchAutopilot;
    private EditText cmdInput;
    private TextView cmdOut;
    private EditText editPkg;
    private LinearLayout listGames;
    private File packDir;
    private List<String> games = new ArrayList<>();
    private boolean updatingSwitch = false;
    private boolean refreshing = false;
    private boolean pendingRefresh = false;
    private boolean rootPromptShown = false;
    private long lastGuardNotify = 0;
    private long lastAutoStart = 0;
    private String lastDaemon = "";
    private NetProxyCore core;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTick = new Runnable() {
        @Override public void run() {
            refreshStatus();
            refreshHandler.postDelayed(this, 8000);
        }
    };

    private static final String STATUS_CMD =
            "echo \"game=$(cat /data/adb/game-mode-status 2>/dev/null)\"; " +
            "sh /data/adb/game-auto.sh lite 2>&1; echo; " +
            "echo '--- 游戏列表 ---'; cat /data/adb/game-mode-games.txt 2>/dev/null";

    private void applySystemBarIcons() {
        try {
            boolean night = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            if (Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController ctrl = getWindow().getInsetsController();
                if (ctrl != null) {
                    int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ctrl.setSystemBarsAppearance(night ? 0 : mask, mask);
                }
                return;
            }
            android.view.View decor = getWindow().getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (Build.VERSION.SDK_INT >= 23) {
                if (night) flags &= ~android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                else flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                if (night) flags &= ~android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                else flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        } catch (Exception ignored) {}
    }

    private void setupEdgeToEdge() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                getWindow().setDecorFitsSystemWindows(false);
            } else {
                android.view.View decor = getWindow().getDecorView();
                decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                        | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
            try {
                getWindow().setStatusBarColor(0);
                getWindow().setNavigationBarColor(0);
            } catch (Exception ignored) {}
            if (Build.VERSION.SDK_INT >= 29) {
                try { getWindow().setNavigationBarContrastEnforced(false); } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        final android.view.View root = findViewById(R.id.pagerRoot);
        if (root == null) return;
        root.setOnApplyWindowInsetsListener(new android.view.View.OnApplyWindowInsetsListener() {
            @Override public android.view.WindowInsets onApplyWindowInsets(
                    android.view.View v, android.view.WindowInsets in) {
                int l, t, r, b;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets ins = in.getInsets(
                            android.view.WindowInsets.Type.systemBars()
                                    | android.view.WindowInsets.Type.displayCutout());
                    l = ins.left; t = ins.top; r = ins.right; b = ins.bottom;
                } else {
                    l = in.getSystemWindowInsetLeft();
                    t = in.getSystemWindowInsetTop();
                    r = in.getSystemWindowInsetRight();
                    b = in.getSystemWindowInsetBottom();
                }
                v.setPadding(l, t, r, b);
                return in;
            }
        });
        root.requestApplyInsets();
    }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(ThemeManager.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.apply(this);
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                getWindow().getAttributes().layoutInDisplayCutoutMode =
                        android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
        } catch (Exception ignored) {}
        applySystemBarIcons();
        packDir = new File(getFilesDir(), "pack");
        core = new NetProxyCore();
        setContentView(R.layout.activity_pager);
        setupEdgeToEdge();
        pager = (PagerLayout) findViewById(R.id.pager);
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View mainRoot = inflater.inflate(R.layout.activity_main, pager, false);
        android.view.View moreRoot = inflater.inflate(R.layout.activity_more, pager, false);
        android.view.View chatRoot = inflater.inflate(R.layout.activity_chat, pager, false);
        android.view.View logRoot = inflater.inflate(R.layout.activity_log, pager, false);
        pager.addView(mainRoot);
        pager.addView(moreRoot);
        pager.addView(chatRoot);
        pager.addView(logRoot);


        pillStatus = findViewById(R.id.pillStatus);
        txtUpdated = findViewById(R.id.txtUpdated);
        txtService = findViewById(R.id.txtService);
        txtExit = findViewById(R.id.txtExit);
        txtDaemon = findViewById(R.id.txtDaemon);
        txtPaused = findViewById(R.id.txtPaused);
        txtForeground = findViewById(R.id.txtForeground);
        txtGameState = findViewById(R.id.txtGameState);
        txtGameCount = findViewById(R.id.txtGameCount);
        txtOutput = findViewById(R.id.txtOutput);
        txtMood = findViewById(R.id.txtMood);
        txtCredit = findViewById(R.id.txtCredit);
        whaleGirl = findViewById(R.id.whaleGirl);
        whaleGirl.setImageResource(Characters.resolve(this));
        switchGame = findViewById(R.id.switchGame);
        switchAutoDetect = findViewById(R.id.switchAutoDetect);
        switchAutoNode = findViewById(R.id.switchAutoNode);
        txtGameHint = findViewById(R.id.txtGameHint);
        txtRoot = findViewById(R.id.txtRoot);
        txtLang = findViewById(R.id.txtLang);
        txtHeroSub = findViewById(R.id.txtHeroSub);
        txtHeroTitle = findViewById(R.id.txtHeroTitle);
        switchLog = findViewById(R.id.switchLog);
        editPkg = findViewById(R.id.editPkg);
        listGames = findViewById(R.id.listGames);

        switchGame.setThumbTintList(ColorStateList.valueOf(ThemeManager.accent(MainActivity.this)));
        switchGame.setTrackTintList(ColorStateList.valueOf(col(R.color.stroke)));
        switchAutoDetect.setThumbTintList(ColorStateList.valueOf(ThemeManager.accent(MainActivity.this)));
        switchAutoDetect.setTrackTintList(ColorStateList.valueOf(col(R.color.stroke)));
        switchAutoNode.setThumbTintList(ColorStateList.valueOf(ThemeManager.accent(MainActivity.this)));
        switchAutoNode.setTrackTintList(ColorStateList.valueOf(col(R.color.stroke)));
        switchLog.setThumbTintList(ColorStateList.valueOf(ThemeManager.accent(MainActivity.this)));
        switchLog.setTrackTintList(ColorStateList.valueOf(col(R.color.stroke)));
        switchAutoDetect.setChecked(Prefs.autoDetect(this));
        switchAutoNode.setChecked(Prefs.autoNode(this));
        switchLog.setChecked(Prefs.logging(this));
        switchAutopilot = findViewById(R.id.switchAutopilot);
        cmdInput = findViewById(R.id.cmdInput);
        cmdOut = findViewById(R.id.cmdOut);
        switchAutopilot.setThumbTintList(ColorStateList.valueOf(ThemeManager.accent(MainActivity.this)));
        switchAutopilot.setTrackTintList(ColorStateList.valueOf(col(R.color.stroke)));
        switchAutopilot.setChecked(Prefs.autopilot(this));
        if (Prefs.autopilot(this)) setAutopilotScript(true);
        switchAutopilot.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                Prefs.setAutopilot(MainActivity.this, isChecked);
                setAutopilotScript(isChecked);
                txtOutput.setText(I18n.t(MainActivity.this, isChecked ? "自动驾驶已开启" : "自动驾驶已关闭"));
            }
        });
        findViewById(R.id.btnCmdRun).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String text = cmdInput.getText().toString().trim();
                if (text.isEmpty()) return;
                cmdOut.setVisibility(View.VISIBLE);
                cmdOut.setText(I18n.t(MainActivity.this, "执行中…"));
                exec.execute(new Runnable() {
                    @Override public void run() {
                        final String r = Brain.command(MainActivity.this, text, core);
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                cmdOut.setText(I18n.t(MainActivity.this, r));
                                cmdInput.setText("");
                                refreshStatus();
                            }
                        });
                    }
                });
            }
        });

        switchGame.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                if (isChecked) switchGameMode(true);
                else switchGameMode(false);
            }
        });
        switchAutoDetect.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                setAutoOption(true, isChecked);
            }
        });
        switchAutoNode.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                setAutoOption(false, isChecked);
            }
        });
        switchLog.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                if (updatingSwitch) return;
                setLoggingOption(isChecked);
            }
        });

        findViewById(R.id.btnProxyOff).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("关闭代理", "关闭后所有流量直连，后台守护会暂停自动重启。确认关闭吗？", new Runnable() {
                    @Override public void run() { switchProxyEnabled(false); }
                });
            }
        });
        findViewById(R.id.btnProxyOn).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchProxyEnabled(true); }
        });
        findViewById(R.id.btnInstall).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("安装 / 更新后台组件", "会写入 /data/adb 并启动守护，需要 root 授权。继续吗？", new Runnable() {
                    @Override public void run() { installComponents(); }
                });
            }
        });
        findViewById(R.id.btnStart).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runAction("sh /data/adb/start-extras.sh 2>&1"); }
        });
        findViewById(R.id.btnRefresh).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshStatus(); }
        });
        findViewById(R.id.btnAdd).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { addGame(); }
        });
        findViewById(R.id.btnPick).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickApp(); }
        });
        findViewById(R.id.btnRoot).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestRootPermission(); }
        });
        findViewById(R.id.btnNodes).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                NodePanel.show(MainActivity.this, exec, new NodePanel.OnChanged() {
                    @Override public void run() { refreshStatus(); }
                });
            }
        });
        findViewById(R.id.btnOptimal).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("一键最优配置", "会先备份并检查配置（auto_start、Auto block/伪节点、Play 分流、IPv6/DNS 报告），再清除代理暂停、Proxy 设为 Auto、Speed 设为实测最快节点、清除游戏锁定并拉起守护；不改 DNS/IPv6/分流规则，继续吗？", new Runnable() {
                    @Override public void run() { runOptimal(); }
                });
            }
        });
        txtKernelNotice = findViewById(R.id.txtKernelNotice);
        txtVersions = findViewById(R.id.txtVersions);
        txtKernelNotice.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pager.setCurrentPage(1, true); }
        });
        txtLang.setText(I18n.isEnglish(this) ? "中文" : "EN");
        findViewById(R.id.txtLang).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showLanguageDialog(); }
        });
        findViewById(R.id.btnRepair).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("自修复", "会清除代理暂停、重启 NetProxy 并拉起守护，确认修复吗？", new Runnable() {
                    @Override public void run() { runSelfRepair(); }
                });
            }
        });
        findViewById(R.id.btnConfigRepair).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirm("配置修复", "会检查并修正 auto_start、Auto 组 block/伪节点，随后重启 NetProxy；不会重置 DNS、IPv6 或分流规则。继续吗？", new Runnable() {
                    @Override public void run() { runConfigRepair(); }
                });
            }
        });

        View.OnClickListener creditClick = new View.OnClickListener() {
            @Override public void onClick(View v) { showCredits(); }
        };
        findViewById(R.id.heroCard).setOnClickListener(creditClick);
        whaleGirl.setOnClickListener(creditClick);
        txtCredit.setOnClickListener(creditClick);
        ObjectAnimator pulse = ObjectAnimator.ofFloat(pillStatus, "alpha", 0.68f, 1f);
        pulse.setDuration(1700);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.start();
        View hero = findViewById(R.id.heroCard);
        hero.setAlpha(0f);
        hero.setTranslationY(dp(10));
        hero.animate().alpha(1f).translationY(0f).setDuration(600).start();
        ObjectAnimator floatAnim = ObjectAnimator.ofFloat(whaleGirl, "translationY", 0f, -dp(5), 0f);
        floatAnim.setDuration(2600);
        floatAnim.setStartDelay(300);
        floatAnim.setRepeatCount(ObjectAnimator.INFINITE);
        floatAnim.start();
        buildTips();
        checkRootOnStart();
        askPermissionsOnFirstRun();
        maybeCheckKernel();
        exec.execute(new Runnable() {
            @Override public void run() { Extras.autoCheckAppUpdate(MainActivity.this); }
        });
        exec.execute(new Runnable() {
            @Override public void run() { Extras.autoBackup(MainActivity.this); }
        });
        registerShortcuts();
        setupPredictiveBack();
        handleShortcut(getIntent());

        I18n.localize(this);
        morePage = new MorePage(this, moreRoot);
        chatPage = new ChatPage(this, chatRoot);
        logPage = new LogPage(this, logRoot);
        NavBar.bindPager(this, pager);
        I18n.localize(this);
        shownPages = new boolean[4];
        pager.setOnPageChangedListener(new PagerLayout.OnPageChangedListener() {
            @Override public void onPageSelected(int index) { animatePageIfNeeded(index); }
        });
        animatePageIfNeeded(0);
        animateView(txtMood, 380);
        animateView(pillStatus, 300);
    }

    private boolean[] shownPages;

    private void animatePageIfNeeded(int index) {
        if (shownPages == null || index < 0 || index >= shownPages.length) return;
        if (shownPages[index]) return;
        shownPages[index] = true;
        if (pager == null) return;
        View page = pager.getChildAt(index);
        if (page == null) return;
        page.setAlpha(0.85f);
        page.setTranslationY(dp(16));
        page.animate().alpha(1f).translationY(0f).setDuration(280)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    private void animateView(View v, long delay) {
        if (v == null) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(10));
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(320)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    public void goHome() {
        if (pager != null) pager.setCurrentPage(0, true);
    }

    private void setupPredictiveBack() {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override public void onBackInvoked() { handleBack(); }
                    });
        } catch (Exception ignored) {}
    }

    private void handleBack() {
        if (pager != null && pager.getCurrentPage() != 0) {
            pager.setCurrentPage(0, true);
            return;
        }
        finish();
    }

    @Override public void onBackPressed() {
        handleBack();
    }

    public void openChatWithLog(String text, String source) {
        if (chatPage != null) chatPage.openForward(text, source);
        if (pager != null) pager.setCurrentPage(2, true);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (chatPage != null) chatPage.onActivityResult(requestCode, resultCode, data);
    }

    @Override protected void onResume() {
        super.onResume();
        if (logPage != null) logPage.pageResume();
        refreshCharacter();
        refreshHandler.removeCallbacks(refreshTick);
        Anim.pressAll(getWindow().getDecorView());
        Anim.pressRows(getWindow().getDecorView());
        refreshStatus();
        refreshHandler.postDelayed(refreshTick, 8000);
    }

    @Override protected void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshTick);
    }

    private void buildTips() {
        final LinearLayout box = (LinearLayout) findViewById(R.id.tipsBox);
        if (box == null) return;
        final String[] tips = new String[] {
            "1. 首次启动先看权限检查，通知与 root 按需授权；之后随时可在「更多功能 → 权限管理」查看状态并重新申请。",
            "2. 首次使用先点「安装 / 更新后台组件」；临时 root 重启后需要重新授权，装新包也要再点一次才会换脚本。",
            "3. 关闭「自动识别游戏」后只认游戏列表；列表可输入包名，也可点「选择」从已安装应用多选添加，支持搜索与全部/仅游戏切换。",
            "4. 关闭「自动选择最快节点」后，Speed 节点在 NetProxy 里手选；Auto 仍由 URLTest 自动选。",
            "5. 『更多功能 → 节点面板』可看 Auto 组节点的实测延迟，点节点可设为 Speed 或 Proxy 节点，右上角可刷新。",
            "6. 「一键最优配置」先做安全配置修复，再把 Proxy 设为 Auto、Speed 设为最快节点并拉起守护；「配置修复」只做配置检查修复，写入前先备份 .bak。",
            "7. 快捷设置里可添加「代理开关」「游戏模式」磁贴；桌面长按可添加鲸鱼代理小组件。",
            "8. 「更多功能」里有条件自动切换（WiFi/蜂窝、夜间时段、低电量）、分应用直连、节点延迟历史、游戏列表导出导入、一键回滚与配置对比、检查更新；规则保存后守护每 30 秒检查一次。",
            "9. 「导出设置 / 导入设置」把规则、定时、AI 记忆、开发者模式与各开关写到 Download/FeiyuNetProxy/netproxy-settings.json，可随时读回。",
            "10. AI 管家可说「记住……」存偏好、说「23 点关代理」设定时、列节点与切节点、增删游戏；权限分三级（模型设置里开关）：网络开关默认开，规则与列表、高级操作默认关，越权会被拒绝。",
            "11. 关闭「保存运行日志」后守护不再写日志；日志页可把异常转发给 AI 管家；AI 对话与状态摘要会发给模型接口，Key 只存本机。",
            "12. 守护掉线会发通知并尝试自动拉起；状态读不到时到「更多功能 → 状态缓存」看上次成功状态与时间。",
            "13. 「更多功能 → 内核版本」可检查 NetProxy 内核有没有新版；启动时每 12 小时自动查一次，有新版会在首页横幅提示并发通知。"
        };
        int accent = ThemeManager.accent(MainActivity.this);
        int muted = col(R.color.muted);
        // 折叠：默认只显示前 2 条，点「展开全部」看其余
        final boolean[] expanded = new boolean[] { false };
        final Runnable rebuild = new Runnable() {
            @Override public void run() {
                box.removeAllViews();
                int show = expanded[0] ? tips.length : Math.min(2, tips.length);
                for (int i = 0; i < show; i++) {
                    String t = I18n.tr(MainActivity.this, tips[i]);
                    String body = t;
                    String num = String.valueOf(i + 1);
                    int dot = t.indexOf(". ");
                    if (dot > 0 && dot <= 3) {
                        num = t.substring(0, dot);
                        body = t.substring(dot + 2);
                    }
                    TextView tv = new TextView(MainActivity.this);
                    android.text.SpannableString ss = new android.text.SpannableString(num + "   " + body);
                    int n = num.length();
                    ss.setSpan(new android.text.style.ForegroundColorSpan(accent), 0, n, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ss.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, n, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ss.setSpan(new android.text.style.AbsoluteSizeSpan(13, true), 0, n, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ss.setSpan(new android.text.style.ForegroundColorSpan(muted), n, ss.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ss.setSpan(new android.text.style.AbsoluteSizeSpan(12, true), n, ss.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    tv.setText(ss);
                    tv.setLineSpacing(dp(4), 1.15f);
                    tv.setBackgroundResource(R.drawable.bg_row);
                    tv.setPadding(dp(12), dp(10), dp(12), dp(10));
                    tv.setSingleLine(false);
                    tv.setMaxLines(Integer.MAX_VALUE);
                    tv.setEllipsize(null);
                    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    tlp.topMargin = dp(8);
                    box.addView(tv, tlp);
                }
                if (tips.length > 2) {
                    TextView toggle = new TextView(MainActivity.this);
                    toggle.setText(expanded[0]
                            ? I18n.t(MainActivity.this, "收起提示")
                            : I18n.t(MainActivity.this, "展开全部（") + tips.length + I18n.t(MainActivity.this, " 条）"));
                    toggle.setTextColor(accent);
                    toggle.setTextSize(12);
                    toggle.setGravity(android.view.Gravity.CENTER);
                    toggle.setPadding(dp(10), dp(10), dp(10), dp(10));
                    toggle.setBackgroundResource(R.drawable.bg_row);
                    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    tlp.topMargin = dp(8);
                    toggle.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            expanded[0] = !expanded[0];
                            run();
                        }
                    });
                    box.addView(toggle, tlp);
                }
            }
        };
        rebuild.run();
    }


    private void askPermissionsOnFirstRun() {
        if (Perms.firstRunDone(this)) return;
        Perms.markFirstRunDone(this);
        final TextView body = new TextView(this);
        body.setText(I18n.tr(this, Perms.status(this)));
        body.setTextColor(col(R.color.text));
        body.setTextSize(13);
        body.setLineSpacing(dp(3), 1f);
        body.setPadding(0, dp(8), 0, dp(4));
        FeiyuDialog.withBody(this, "首次启动 · 权限检查",
                "鲸鱼代理需要以下权限才能正常工作；现在授权或稍后到「更多功能 → 权限管理」再处理。",
                body, "去授权", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Perms.requestNotif(MainActivity.this);
                        requestRootPermission();
                    }
                }, null, null, "稍后");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (morePage != null) morePage.onPermissionResult(requestCode, permissions, grantResults);
        if (requestCode == Perms.REQ_NOTIF) {
            toast(I18n.t(this, Perms.notifGranted(this) ? "通知权限已授权" : "通知权限未授权"));
        }
    }

    private void pickApp() {
        toast(I18n.t(this, "读取应用列表…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                try {
                    final PackageManager pm = getPackageManager();
                    List<ApplicationInfo> all = pm.getInstalledApplications(PackageManager.GET_META_DATA);
                    final List<ApplicationInfo> apps = new ArrayList<>();
                    final Map<String, String> labels = new HashMap<>();
                    for (ApplicationInfo ai : all) {
                        if (getPackageName().equals(ai.packageName)) continue;
                        // 只列非系统应用：跳过系统应用与系统应用更新
                        if ((ai.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) continue;
                        apps.add(ai);
                        labels.put(ai.packageName, android.text.TextUtils.htmlEncode(ai.loadLabel(pm).toString()));
                    }
                    Collections.sort(apps, new Comparator<ApplicationInfo>() {
                        @Override public int compare(ApplicationInfo a, ApplicationInfo b) {
                            String la = labels.get(a.packageName), lb = labels.get(b.packageName);
                            return (la == null ? "" : la).compareToIgnoreCase(lb == null ? "" : lb);
                        }
                    });
                    runOnUiThread(new Runnable() {
                        @Override public void run() { showAppPicker(pm, apps, labels); }
                    });
                } catch (Exception e) {
                    final String msg = e.getMessage();
                    runOnUiThread(new Runnable() {
                        @Override public void run() { toast("读取应用列表失败：" + msg); }
                    });
                }
            }
        });
    }

    private void showAppPicker(final PackageManager pm, final List<ApplicationInfo> apps, final Map<String, String> labels) {
        if (apps.isEmpty()) { toast("没有可选的非系统应用"); return; }
        final LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        final EditText search = new EditText(this);
        search.setHint(I18n.t(this, "搜索应用名称或包名"));
        search.setTextColor(col(R.color.text));
        search.setHintTextColor(col(R.color.muted));
        search.setTextSize(13);
        search.setSingleLine(true);
        search.setBackgroundResource(R.drawable.bg_input);
        int sp = dp(10);
        search.setPadding(sp, sp, sp, sp);
        wrap.addView(search);
        final LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams frLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        frLp.topMargin = dp(8);
        wrap.addView(filterRow, frLp);
        final String[] query = new String[] { "" };
        ScrollView sv = new ScrollView(this);
        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        sv.addView(listBox);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        svLp.topMargin = dp(10);
        wrap.addView(sv, svLp);

        final java.util.LinkedHashSet<String> selected = new java.util.LinkedHashSet<String>();
        final android.app.Dialog dlg = FeiyuDialog.withBody(this, "选择游戏 / 应用", null, wrap,
                "确认添加", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (selected.isEmpty()) {
                            FeiyuDialog.keepOpen();
                            toast(I18n.t(MainActivity.this, "先勾选要添加的应用"));
                            return;
                        }
                        java.util.List<String> list = new ArrayList<String>(selected);
                        addGamePackagesAsync(list);
                    }
                }, null, null, "取消");
        final Button confirmBtn = (Button) dlg.getWindow().getDecorView().findViewWithTag("feiyu_ok");
        if (confirmBtn != null) confirmBtn.setText(I18n.t(this, "确认添加（0）"));

        final boolean[] onlyGames = new boolean[] { false };
        final TextView[] tabs = new TextView[2];
        final Runnable render = new Runnable() {
            @Override public void run() {
                listBox.removeAllViews();
                int shown = 0;
                String q = query[0] == null ? "" : query[0].trim().toLowerCase();
                for (int i = 0; i < apps.size(); i++) {
                    final ApplicationInfo ai = apps.get(i);
                    boolean isGame = Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME;
                    if (onlyGames[0] && !isGame) continue;
                    String label = labels.get(ai.packageName);
                    if (label == null) label = ai.packageName;
                    if (!q.isEmpty() && !label.toLowerCase().contains(q) && !ai.packageName.toLowerCase().contains(q)) continue;
                    final String pkg = ai.packageName;
                    final boolean fGame = isGame;
                    final String fLabel = label;
                    final TextView row = new TextView(MainActivity.this);
                    row.setText(rowText(selected.contains(pkg), fGame, fLabel, pkg));
                    row.setTextColor(col(R.color.text));
                    row.setTextSize(13);
                    row.setLineSpacing(dp(2), 1f);
                    row.setBackgroundResource(R.drawable.bg_row);
                    row.setPadding(dp(12), dp(10), dp(12), dp(10));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = dp(6);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            if (selected.contains(pkg)) selected.remove(pkg);
                            else selected.add(pkg);
                            row.setText(rowText(selected.contains(pkg), fGame, fLabel, pkg));
                            if (confirmBtn != null) confirmBtn.setText(I18n.t(MainActivity.this, "确认添加（" + selected.size() + "）"));
                        }
                    });
                    listBox.addView(row, lp);
                    shown++;
                }
                if (shown == 0) {
                    TextView empty = new TextView(MainActivity.this);
                    empty.setText(I18n.t(MainActivity.this, "没有可显示的应用"));
                    empty.setTextColor(col(R.color.muted));
                    empty.setTextSize(12);
                    empty.setPadding(dp(6), dp(12), dp(6), dp(4));
                    listBox.addView(empty);
                }
            }
        };
        String[] tabTexts = new String[] { "全部应用", "仅游戏" };
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            TextView tab = new TextView(this);
            tab.setText(I18n.t(this, tabTexts[i]));
            tab.setTextSize(12);
            tab.setPadding(dp(14), dp(8), dp(14), dp(8));
            tab.setBackgroundResource(R.drawable.bg_chip);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(8);
            tab.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    onlyGames[0] = idx == 1;
                    tabs[0].setTextColor(idx == 0 ? ThemeManager.accent(MainActivity.this) : col(R.color.muted));
                    tabs[1].setTextColor(idx == 1 ? ThemeManager.accent(MainActivity.this) : col(R.color.muted));
                    render.run();
                }
            });
            tabs[i] = tab;
            filterRow.addView(tab, lp);
        }
        tabs[0].setTextColor(ThemeManager.accent(MainActivity.this));
        tabs[1].setTextColor(col(R.color.muted));
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s2, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s2, int st, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                query[0] = e == null ? "" : e.toString();
                render.run();
            }
        });
        render.run();
    }

    private String rowText(boolean checked, boolean isGame, String label, String pkg) {
        return (checked ? "☑ " : "☐ ") + (isGame ? "🎮 " : "") + label + "\n" + pkg;
    }

    private void addGamePackagesAsync(java.util.List<String> list) {
        final java.util.List<String> ok = new ArrayList<String>();
        for (String p : list) {
            if (p != null && p.matches("[A-Za-z0-9._]+")) ok.add(p);
        }
        if (ok.isEmpty()) { toast("包名格式不对"); return; }
        exec.execute(new Runnable() {
            @Override public void run() {
                StringBuilder cmd = new StringBuilder("f=/data/adb/game-mode-games.txt; touch \"$f\"; ");
                for (String p : ok) {
                    cmd.append("if grep -qxF '").append(p).append("' \"$f\"; then :; ")
                       .append("else echo '").append(p).append("' >> \"$f\"; fi; ");
                }
                execRoot(cmd.toString());
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        toast(I18n.t(MainActivity.this, "已加入 ") + ok.size() + I18n.t(MainActivity.this, " 项"));
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void registerShortcuts() {
        if (Build.VERSION.SDK_INT < 25) return;
        try {
            android.content.pm.ShortcutManager sm = (android.content.pm.ShortcutManager) getSystemService(SHORTCUT_SERVICE);
            if (sm == null) return;
            java.util.List<android.content.pm.ShortcutInfo> list = new java.util.ArrayList<android.content.pm.ShortcutInfo>();
            String[][] defs = new String[][] {
                    {"chat", "大肥鱼", "和大肥鱼说话", "feiyu://open/chat"},
                    {"logs", "日志", "打开运行日志", "feiyu://open/logs"},
                    {"update", "检查更新", "检查新版本", "feiyu://open/update"}
            };
            for (int i = 0; i < defs.length; i++) {
                String[] d = defs[i];
                android.content.Intent it = new android.content.Intent(
                        Intent.ACTION_VIEW, android.net.Uri.parse(d[3]));
                it.setClass(this, MainActivity.class);
                list.add(new android.content.pm.ShortcutInfo.Builder(this, d[0])
                        .setShortLabel(I18n.t(this, d[1]))
                        .setLongLabel(I18n.t(this, d[2]))
                        .setIcon(android.graphics.drawable.Icon.createWithResource(this, R.mipmap.ic_launcher))
                        .setIntent(it).build());
            }
            sm.setDynamicShortcuts(list);
        } catch (Exception ignored) {}
    }

    private void handleShortcut(Intent it) {
        try {
            if (it == null || it.getData() == null) return;
            android.net.Uri u = it.getData();
            if (!"feiyu".equals(u.getScheme()) || !"open".equals(u.getHost())) return;
            String p = u.getPath();
            if (p == null) return;
            if (p.endsWith("/chat")) { pager.setCurrentPage(2, false); }
            else if (p.endsWith("/logs")) { pager.setCurrentPage(3, false); }
            else if (p.endsWith("/update")) {
                pager.setCurrentPage(1, false);
                if (morePage != null) morePage.openUpdateCheck();
            }
        } catch (Exception ignored) {}
    }

    private void maybeCheckKernel() {
        if (!Extras.needKernelCheck(this, 12L * 3600L * 1000L)) {
            showNotices();
            return;
        }
        exec.execute(new Runnable() {
            @Override public void run() {
                Extras.checkKernelUpdate(MainActivity.this, true);
                runOnUiThread(new Runnable() {
                    @Override public void run() { showNotices(); }
                });
            }
        });
    }

    private String foregroundLabels(java.util.List<String> fg) {
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < fg.size() && shown < 2; i++) {
            String pkg = fg.get(i);
            String name = pkg;
            try {
                android.content.pm.ApplicationInfo ai = getPackageManager().getApplicationInfo(pkg, 0);
                CharSequence cs = getPackageManager().getApplicationLabel(ai);
                if (cs != null && cs.length() > 0) name = cs.toString();
            } catch (Exception ignored) {}
            if (sb.length() > 0) sb.append(" · ");
            sb.append(name);
            shown++;
        }
        if (fg.size() > shown) sb.append(" +").append(fg.size() - shown);
        return sb.toString();
    }

    private void updateVersions() {
        if (txtVersions == null) return;
        String app = "";
        try { app = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        String sc = Extras.scriptVersion(this);
        String kn = Extras.kernelCurrent(this);
        txtVersions.setText(I18n.t(this, "软件") + " v" + (app.isEmpty() ? "—" : app)
                + "  ·  " + I18n.t(this, "后台组件") + " " + (sc.isEmpty() ? "—" : "v" + sc)
                + "  ·  " + I18n.t(this, "内核") + " " + (kn.isEmpty() ? "—" : kn));
    }

    private void showNotices() {
        if (txtKernelNotice == null) return;
        String n = Extras.kernelNotice(this);
        String sn = Extras.scriptNotice(this);
        StringBuilder sb = new StringBuilder();
        if (n != null && !n.isEmpty()) sb.append(I18n.tr(this, n));
        if (sn != null && !sn.isEmpty()) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(I18n.tr(this, sn));
        }
        if (sb.length() == 0) {
            txtKernelNotice.setVisibility(View.GONE);
        } else {
            txtKernelNotice.setVisibility(View.VISIBLE);
            txtKernelNotice.setText(sb.toString());
        }
        updateVersions();
    }

    private void showCredits() {
        FeiyuDialog.info(this, "鲸鱼娘 · 溟月",
                "社区二创形象，非 DeepSeek 官方。\n\n" +
                        "原型设计：上善无形 / 上善\n" +
                        "DeepSeek 拟人化二次设计：ZipZipPipe\n" +
                        "衍生制作与整理：bloodarea\n\n" +
                        "许可：CC BY-NC-SA 4.0（署名—非商业性使用—相同方式共享）\n" +
                        "图片：女仆鲸鱼娘立绘（萌娘百科 DeepSeek娘条目）\n" +
                        "图集：github.com/Iphsiibl/deepseek-whale-girl-gallery\n\n" +
                        "本应用禁止商用；一切要钱卖软件的都是骗子。");
    }

    private int col(int id) {
        return getResources().getColor(id, getTheme());
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void setPill(TextView view, String text, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(34, Color.red(color), Color.green(color), Color.blue(color)));
        g.setStroke(dp(1), Color.argb(95, Color.red(color), Color.green(color), Color.blue(color)));
        g.setCornerRadius(dp(60));
        view.setBackground(g);
        view.setTextColor(color);
        view.setText(text);
    }

    private void setAutopilotScript(final boolean on) {
        exec.execute(new Runnable() {
            @Override public void run() {
                try { execRoot("sh /data/adb/netproxy-autopilot.sh " + (on ? "on" : "off")); } catch (Exception ignored) {}
            }
        });
    }

    void refreshCharacter() {
        try {
            int res = Characters.resolve(this);
            if (whaleGirl != null) whaleGirl.setImageResource(res);
            if (txtHeroSub != null) txtHeroSub.setText(I18n.t(this, Characters.display(this)) + " · " + I18n.t(this, "自动选路"));
            if (txtHeroTitle != null) txtHeroTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, I18n.isEnglish(this) ? 28f : 42f);
            if (chatPage != null) chatPage.refreshCharacter();
        } catch (Exception ignored) {}
    }

    private void confirm(String title, String message, final Runnable onOk) {
        FeiyuDialog.confirm(this, title, message, "确认", onOk);
    }

    private void showLanguageDialog() {
        final String[] names = new String[] { "简体中文", "English" };
        boolean en = I18n.isEnglish(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        final android.app.Dialog dlg = FeiyuDialog.withBody(this, "语言 / Language", null, box, "取消",
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { }
                }, null, null, null);
        for (int i = 0; i < names.length; i++) {
            final int which = i;
            TextView row = new TextView(this);
            boolean sel = (i == 1) == en;
            row.setText((sel ? "●  " : "○  ") + names[i]);
            row.setTextColor(sel ? ThemeManager.accent(MainActivity.this) : col(R.color.text));
            row.setTextSize(15);
            row.setBackgroundResource(R.drawable.bg_row);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    I18n.setLanguage(MainActivity.this, which == 0 ? "zh" : "en");
                    dlg.dismiss();
                    recreate();
                }
            });
            box.addView(row, lp);
        }
    }

    private void refreshStatus() {
        if (refreshing) { pendingRefresh = true; return; }
        refreshing = true;
        txtUpdated.setText(I18n.t(MainActivity.this, "正在读取状态…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final String out = execRoot(STATUS_CMD);
                NetProxyCore.State nativeState = core.readState();
                if (Prefs.autopilot(MainActivity.this) && !nativeState.paused && !"ready".equals(nativeState.serviceState)) {
                    try { core.restartService(); nativeState = core.readState(); } catch (Exception ignored) {}
                }
                try { Extras.recordDelays(MainActivity.this, core.delays()); } catch (Exception ignored) {}
                try { Brain.autoSample(MainActivity.this, core); } catch (Exception ignored) {}
                try { Extras.runDueSchedules(MainActivity.this); } catch (Exception ignored) {}
                final NetProxyCore.State finalState = nativeState;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        refreshing = false;
                        parseStatus(out, finalState);
                        if (pendingRefresh) { pendingRefresh = false; refreshStatus(); }
                    }
                });
            }
        });
    }

    private void parseStatus(String out, NetProxyCore.State nativeState) {
        String state = "", paused = "", daemon = "", proxy = "", auto = "", gameMode = "";
        List<String> fg = new ArrayList<>();
        List<String> nextGames = new ArrayList<>();
        boolean inGames = false;
        for (String raw : out.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("--- 游戏列表 ---")) { inGames = true; continue; }
            if (inGames) {
                if (!line.isEmpty()) nextGames.add(line);
                continue;
            }
            if (line.startsWith("game=")) gameMode = line.substring(5).trim();
            else if (line.startsWith("state=")) state = line.substring(6).trim();
            else if (line.startsWith("paused=")) paused = line.substring(7).trim();
            else if (line.startsWith("daemon=")) daemon = line.substring(7).trim();
            else if (line.startsWith("proxy=")) proxy = line.substring(6).trim();
            else if (line.startsWith("auto=")) auto = line.substring(5).trim();
            else if (line.startsWith("foreground=")) fg.add(line.substring(11).trim());
        }

        // 脚本版本（lite 输出 script=）
        for (String raw : out.split("\\r?\\n")) {
            String l = raw.trim();
            if (l.startsWith("script=")) Extras.setScriptVersion(this, l.substring(7).trim());
        }
        try { Extras.notifyScriptIfNeeded(this); } catch (Exception ignored) {}
        showNotices();
        updateVersions();
        // 状态缓存：成功读到服务状态就存
        if (!state.isEmpty() || !proxy.isEmpty()) {
            if (I18n.isEnglish(this)) {
                Extras.saveState(this, "Service " + (state.isEmpty() ? "unknown" : state) + " · Proxy " + (proxy.isEmpty() ? "—" : proxy) + " · Guard " + (daemon.isEmpty() ? "—" : daemon));
            } else {
                Extras.saveState(this, "服务 " + (state.isEmpty() ? "未知" : state) + " · Proxy " + (proxy.isEmpty() ? "—" : proxy) + " · 守护 " + (daemon.isEmpty() ? "—" : daemon));
            }
        }
        // 守护告警与临时 root 自动拉起
        lastDaemon = daemon;
        if (nativeState != null && nativeState.rootOk && "stopped".equals(daemon)) {
            long now = System.currentTimeMillis();
            if (lastAutoStart == 0 || now - lastAutoStart > 60000) {
                lastAutoStart = now;
                exec.execute(new Runnable() { @Override public void run() {
                    execRoot("if [ -f /data/adb/netproxy-guard.sh ]; then setsid sh /data/adb/netproxy-guard.sh >/dev/null 2>&1 & fi; if [ -f /data/adb/game-auto.sh ]; then setsid sh /data/adb/game-auto.sh daemon >/dev/null 2>&1 & fi");
                }});
            }
            if (now - lastGuardNotify > 600000) {
                lastGuardNotify = now;
                Extras.notifyGuard(this, "鲸鱼代理", "守护进程没在跑，已尝试自动拉起并提醒。");
            }
        }
        if (nativeState != null) {
            txtRoot.setText(nativeState.rootOk ? "已授权" : "未授权 / 不可用");
            txtRoot.setTextColor(nativeState.rootOk ? col(R.color.good) : col(R.color.warn));
            if (!nativeState.serviceState.isEmpty()) state = nativeState.serviceState;
            if (!nativeState.proxy.isEmpty()) proxy = nativeState.proxy;
            if (nativeState.rootOk) {
                paused = nativeState.paused ? "yes" : "no";
                auto = nativeState.gameAuto ? "on" : "off";
            }
        }

        boolean ready = "ready".equals(state);
        boolean isPaused = "yes".equals(paused);
        boolean starting = "preparing".equals(state) || "starting".equals(state);
        boolean stopping = "stopping".equals(state);
        boolean active = "on".equals(gameMode) && !isPaused;
        boolean usable = !isPaused && (ready || "running".equals(daemon) || !proxy.isEmpty());

        String pillText = "未就绪";
        int pillColor = col(R.color.warn);
        if (isPaused) { pillText = "已暂停"; pillColor = col(R.color.warn); }
        else if (ready) { pillText = "运行中"; pillColor = col(R.color.good); }
        else if ("stopped".equals(state)) { pillText = "已关闭"; pillColor = col(R.color.muted); }
        else if (starting) { pillText = "启动中"; pillColor = col(R.color.warn); }
        else if (stopping) { pillText = "停止中"; pillColor = col(R.color.warn); }
        else if ("failed".equals(state)) { pillText = "启动失败"; pillColor = col(R.color.danger); }
        else if (state.isEmpty()) { pillText = "未就绪"; pillColor = col(R.color.warn); }
        setPill(pillStatus, pillText, pillColor);

        String serviceText = "—";
        if (ready) serviceText = "运行中";
        else if ("stopped".equals(state)) serviceText = "已关闭";
        else if ("failed".equals(state)) serviceText = "启动失败";
        else if (starting) serviceText = "启动中";
        else if (stopping) serviceText = "停止中";
        else if (isPaused) serviceText = "已关闭";
        else serviceText = "状态未知";
        txtService.setText(serviceText);
        txtService.setTextColor(ready ? col(R.color.good) : (isPaused ? col(R.color.warn) : col(R.color.text)));

        String exit = "—";
        if (!proxy.isEmpty()) {
            if ("Auto".equals(proxy)) exit = "Auto（自动）";
            else exit = proxy.replace("Kitty Network/", "");
        }
        txtExit.setText(exit);

        txtDaemon.setText("running".equals(daemon) ? "运行中" : ("stopped".equals(daemon) ? "未运行" : "—"));
        txtDaemon.setTextColor("running".equals(daemon) ? col(R.color.good) : col(R.color.text));

        txtPaused.setText(isPaused ? "已手动暂停" : ("no".equals(paused) ? "正常" : "—"));
        txtPaused.setTextColor(isPaused ? col(R.color.warn) : col(R.color.text));

        if (fg.isEmpty()) txtForeground.setText("—");
        else if (fg.size() == 1 && "com.feiyu.netproxy".equals(fg.get(0))) txtForeground.setText(I18n.t(MainActivity.this, "本应用"));
        else txtForeground.setText(foregroundLabels(fg));

        txtGameState.setText(active ? "已开启 · 节点已固定" : (isPaused ? "代理已手动暂停" : "已关闭 · 跟随 Auto"));
        txtGameState.setTextColor(active ? ThemeManager.accent(MainActivity.this) : col(R.color.muted));

        String mood;
        if (!"running".equals(daemon)) {
            mood = "守护还没起来，点「启动守护」叫我。";
        } else if (isPaused) {
            mood = "我先打个盹，想用时再叫醒我。";
        } else if (!ready && proxy.isEmpty()) {
            mood = "好像还没准备好，点刷新看看？";
        } else if (active) {
            mood = "游戏跑起来了，节点我盯着。";
        } else {
            mood = "网络交给我，你玩你的。";
        }
        txtMood.setText(mood);

        updatingSwitch = true;
        switchGame.setChecked(active);
        switchGame.setEnabled(usable);
        switchGame.setAlpha(usable ? 1f : 0.45f);
        if (nativeState != null && nativeState.rootOk) {
            if (!Prefs.has(this, "autoDetect")) Prefs.setAutoDetect(this, nativeState.autoDetect);
            if (!Prefs.has(this, "autoNode")) Prefs.setAutoNode(this, nativeState.autoNode);
            if (!Prefs.has(this, "logging")) Prefs.setLogging(this, nativeState.logging);
        }
        switchAutoDetect.setChecked(Prefs.autoDetect(this));
        switchAutoNode.setChecked(Prefs.autoNode(this));
        switchLog.setChecked(Prefs.logging(this));
        txtGameHint.setText(Prefs.autoDetect(this) ? "系统分类自动识别；已识别游戏无需配置" : "自动识别已关，只识别列表内游戏");
        updatingSwitch = false;

        games = nextGames;
        renderGames();
        txtUpdated.setText("最后更新 " + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()));
        I18n.localize(this);
    }

    private String join(List<String> items, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    private void renderGames() {
        listGames.removeAllViews();
        txtGameCount.setText(games.size() + " 个");
        if (games.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(I18n.t(MainActivity.this, "还没有游戏，在下方输入包名添加"));
            empty.setTextColor(col(R.color.muted));
            empty.setTextSize(12);
            empty.setPadding(dp(4), dp(10), dp(4), dp(6));
            listGames.addView(empty);
            return;
        }
        for (final String pkg : games) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_row_pressed);
            int pad = dp(11);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, dp(6), 0, 0);
            row.setLayoutParams(rlp);

            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView name = new TextView(this);
            name.setText(pretty.containsKey(pkg) ? pretty.get(pkg) : pkg);
            name.setTextColor(col(R.color.text));
            name.setTextSize(14);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            names.addView(name);
            if (pretty.containsKey(pkg)) {
                TextView sub = new TextView(this);
                sub.setText(pkg);
                sub.setTextColor(col(R.color.muted));
                sub.setTextSize(10);
                sub.setPadding(0, dp(2), 0, 0);
                names.addView(sub);
            }
            row.addView(names);

            TextView remove = new TextView(this);
            remove.setText(I18n.t(MainActivity.this, "移除"));
            remove.setTextColor(col(R.color.danger));
            remove.setTextSize(12);
            remove.setPadding(dp(12), dp(6), dp(4), dp(6));
            remove.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    confirm("移除游戏", "从自动识别列表中移除 " + pkg + "？", new Runnable() {
                        @Override public void run() { removeGame(pkg); }
                    });
                }
            });
            row.addView(remove);
            listGames.addView(row);
        }
    }

    private void addGame() {
        String pkg = editPkg.getText().toString().trim();
        if (addGamePackage(pkg)) editPkg.setText("");
    }

    private boolean addGamePackage(String pkg) {
        if (pkg == null || pkg.isEmpty() || !pkg.matches("[A-Za-z0-9._]+")) {
            toast("包名格式不对");
            return false;
        }
        if (games.contains(pkg)) {
            toast("已经在列表里");
            return false;
        }
        String cmd = "f=/data/adb/game-mode-games.txt; touch \"$f\"; " +
                "if grep -qxF '" + pkg + "' \"$f\"; then echo '已存在'; " +
                "else echo '" + pkg + "' >> \"$f\"; echo '已添加'; fi";
        runAction(cmd);
        return true;
    }

    private void removeGame(final String pkg) {
        String cmd = "f=/data/adb/game-mode-games.txt; " +
                "if grep -qxF '" + pkg + "' \"$f\" 2>/dev/null; then " +
                "grep -vxF '" + pkg + "' \"$f\" > \"$f.tmp\" && mv \"$f.tmp\" \"$f\"; echo '已删除'; " +
                "else echo '未找到'; fi";
        runAction(cmd);
    }

    private void toast(String msg) {
        Toast.makeText(this, I18n.t(this, msg), Toast.LENGTH_SHORT).show();
    }

    private void checkRootOnStart() {
        exec.execute(new Runnable() {
            @Override public void run() {
                final boolean ok = isRootGranted(execRoot("id"));
                if (ok) {
                    if (Prefs.has(MainActivity.this, "autoDetect")) core.setAutoDetect(Prefs.autoDetect(MainActivity.this));
                    if (Prefs.has(MainActivity.this, "autoNode")) core.setAutoNode(Prefs.autoNode(MainActivity.this));
                    if (Prefs.has(MainActivity.this, "logging")) core.setLogging(Prefs.logging(MainActivity.this));
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        updateRootStatus(ok);
                        if (!ok && !rootPromptShown && !isFinishing()) {
                            rootPromptShown = true;
                            showRootDialog();
                        }
                    }
                });
            }
        });
    }

    private boolean isRootGranted(String out) {
        return RootShell.granted(out);
    }

    private void updateRootStatus(boolean ok) {
        if (txtRoot == null) return;
        txtRoot.setText(ok ? "已授权" : "未授权 / 不可用");
        txtRoot.setTextColor(ok ? col(R.color.good) : col(R.color.warn));
    }

    private void showRootDialog() {
        FeiyuDialog.showRoot(this, "需要 root 权限",
                "鲸鱼代理需要 root 权限来读取本机 NetProxy 配置、切换代理、管理游戏守护。\n\n点「请求授权」后，请在 root 管理器弹出的窗口中选「允许」。若用的是临时 root，请先取得临时 root。",
                new Runnable() { @Override public void run() { requestRootPermission(); } });
    }

    private void requestRootPermission() {
        txtOutput.setText(I18n.t(MainActivity.this, "正在请求 root 授权…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final boolean ok = isRootGranted(execRoot("id"));
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        updateRootStatus(ok);
                        if (ok) {
                            Toast.makeText(MainActivity.this, "root 已授权", Toast.LENGTH_SHORT).show();
                            refreshStatus();
                        } else {
                            FeiyuDialog.retry(MainActivity.this, "root 未授权",
                                    "请在 root 管理器中允许本应用；临时 root 需要先取得权限。然后重试。",
                                    new Runnable() { @Override public void run() { requestRootPermission(); } });
                        }
                    }
                });
            }
        });
    }

    private void setLoggingOption(final boolean on) {
        Prefs.setLogging(this, on);
        txtOutput.setText(I18n.t(MainActivity.this, "执行中…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final String msg = core.setLogging(on);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void setAutoOption(final boolean detect, final boolean on) {
        if (detect) Prefs.setAutoDetect(this, on); else Prefs.setAutoNode(this, on);
        txtOutput.setText(I18n.t(MainActivity.this, "执行中…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final String msg = detect ? core.setAutoDetect(on) : core.setAutoNode(on);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runOptimal() {
        txtOutput.setText(I18n.t(MainActivity.this, "正在应用最优配置…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.fullOptimize(); }
                catch (Exception e) { out = "最优配置失败：" + e.getMessage(); }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runSelfRepair() {
        txtOutput.setText(I18n.t(MainActivity.this, "正在自修复…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.selfRepair(); }
                catch (Exception e) { out = "自修复失败：" + e.getMessage(); }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runConfigRepair() {
        txtOutput.setText(I18n.t(MainActivity.this, "正在配置修复…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.repairConfig(); }
                catch (Exception e) { out = "配置修复失败：" + e.getMessage(); }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void switchGameMode(final boolean on) {
        txtOutput.setText(I18n.t(MainActivity.this, "执行中…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.setGameMode(on); }
                catch (Exception e) {
                    String fallback = execRoot("sh /data/adb/game-mode.sh " + (on ? "on" : "off") + " 2>&1");
                    out = fallback.isEmpty() ? "操作失败：" + e.getMessage() : fallback;
                }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void switchProxyEnabled(final boolean on) {
        txtOutput.setText(I18n.t(MainActivity.this, "执行中…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                String out;
                try { out = core.setProxyEnabled(on); }
                catch (Exception e) {
                    String fallback = execRoot("sh /data/adb/proxy-switch.sh " + (on ? "on" : "off") + " 2>&1");
                    out = fallback.isEmpty() ? "操作失败：" + e.getMessage() : fallback;
                }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(msg);
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void runAction(final String cmd) {
        txtOutput.setText(I18n.t(MainActivity.this, "执行中…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                final String out = execRoot(cmd);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(out.isEmpty() ? I18n.t(MainActivity.this, "完成") : I18n.tr(MainActivity.this, out));
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void installComponents() {
        txtOutput.setText(I18n.t(MainActivity.this, "正在复制组件…"));
        exec.execute(new Runnable() {
            @Override public void run() {
                String copyResult;
                try { copyAssets(); copyResult = "组件已复制"; }
                catch (Exception e) { copyResult = "复制失败：" + e.getMessage(); }
                final String copyOut = copyResult;
                runOnUiThread(new Runnable() { @Override public void run() { txtOutput.setText(copyOut); } });
                if (!"组件已复制".equals(copyOut)) return;

                String cmd = "cd '" + packDir.getAbsolutePath() + "' && " +
                        "sh install-netproxy-guard.sh && sh install-game-auto.sh";
                final String out = execRoot(cmd);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        txtOutput.setText(out.isEmpty() ? I18n.t(MainActivity.this, "安装完成") : I18n.tr(MainActivity.this, out));
                        I18n.localize(MainActivity.this);
                        refreshStatus();
                    }
                });
            }
        });
    }

    private void copyAssets() throws Exception {
        if (!packDir.exists() && !packDir.mkdirs()) throw new Exception("无法创建目录");
        AssetManager am = getAssets();
        String[] names = new String[] {
            "adbtool.jar", "toast.sh", "game-mode.sh", "game-auto.sh",
            "install-game-auto.sh", "proxy-switch.sh",
            "netproxy-guard.sh", "install-netproxy-guard.sh", "auto-rules.sh", "netproxy-autopilot.sh",
            "WHALE_GIRL_ATTRIBUTION.md", "WHALE_GIRL_LICENSE.md"
        };
        for (String name : names) {
            InputStream in = null;
            OutputStream out = null;
            try {
                in = am.open(name);
                File dst = new File(packDir, name);
                out = new FileOutputStream(dst);
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            } finally {
                if (in != null) try { in.close(); } catch (Exception ignored) {}
                if (out != null) try { out.close(); } catch (Exception ignored) {}
            }
        }
    }

    private String execRoot(String cmd) {
        Process p = null;
        try {
            String su = RootShell.suPath();
            p = new ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start();
            final Process proc = p;
            final boolean[] finished = new boolean[] { false };
            final boolean[] timedOut = new boolean[] { false };
            Thread watchdog = new Thread(new Runnable() {
                @Override public void run() {
                    try { Thread.sleep(30000); } catch (InterruptedException e) { return; }
                    if (!finished[0]) { timedOut[0] = true; try { proc.destroy(); } catch (Exception ignored) {} }
                }
            });
            watchdog.setDaemon(true);
            watchdog.start();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            int code = p.waitFor();
            finished[0] = true;
            watchdog.interrupt();
            String text = sb.toString().trim();
            if (timedOut[0]) return (text.isEmpty() ? "" : text + "\n") + "[超时]";
            if (code != 0) return (text.isEmpty() ? "" : text + "\n") + "[exit " + code + "]";
            return text;
        } catch (Exception e) {
            return "root 执行失败：" + e.getMessage();
        } finally {
            if (p != null) try { p.destroy(); } catch (Exception ignored) {}
        }
    }

}
