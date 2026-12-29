package com.feiyu.netproxy;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Lightweight in-app localization: Chinese source strings + English dictionary. */
final class I18n {
    private static final String PREFS = "settings";
    private static final String KEY = "lang";
    private static final Map<String, String> EN = new HashMap<>();

    /** 动态输出里的中文短语替换（长句优先）。 */
    private static final String[][] PHRASES = {
        {"网络消防演习（体检式，不做破坏性注入）", "Network fire drill (health check, non-destructive)"},
        {"网络消防演习（真实故障注入）", "Network fire drill (live fault injection)"},
        {"先让服务就绪再做真实演练（当前：", "Get the service ready before a live drill (current: "},
        {"读不到核心 pid，放弃注入（不做盲杀）", "No core pid; aborting injection (no blind kill)"},
        {" 秒后回到 ready ✓", " s to ready ✓"},
        {" 秒内未恢复 ✗，手动重启补救", " s without recovery ✗, restarting manually"},
        {"已手动重启，请刷新状态确认", "Manually restarted; refresh to confirm"},
        {"手动重启也失败：", "Manual restart also failed: "},
        {"③ 探测：204 通 ✓", "3) Probe: 204 OK ✓"},
        {"③ 探测：204 仍失败 ✗", "3) Probe: 204 still failing ✗"},
        {"守护能在核心被杀后自愈，链路可用。", "The guard self-heals after the core is killed; the link is usable."},
        {"自愈链路有问题，建议看 netproxy-guard.log 并适当调大守护频率。", "The recovery path has a problem; check netproxy-guard.log and consider a faster guard interval."},
        {"① 注入：kill -9 ", "1) Inject: kill -9 "},
        {"② 自愈：", "2) Recovery: "},
        {"结论：", "Conclusion: "},
        {"204 探测：", "204 probe: "},
        {"守护进程：", "Guard daemon: "},
        {"条件守护：", "Rules daemon: "},
        {"未在跑（没开规则可忽略）", "not running (ignore if rules are off)"},
        {"脚本文件：", "Script files: "},
        {"配置：", "Config: "},
        {"结果：通过 ", "Result: passed "},
        {" 项，异常 ", " checks, failed "},
        {"。建议：", " . Suggestion: "},
        {"先看守护与日志", "check the guard and logs first"},
        {"检查 NetProxy 是否在运行、是否被其他 VPN 占用", "check whether NetProxy is running and whether another VPN holds the slot"},
        {"出口 IP：", "Exit IP: "},
        {"取不到（网络不通或接口被拦）", "unavailable (no network or request blocked)"},
        {"DNS 解析（DoH 对照）：", "DNS (DoH cross-check): "},
        {"出口国家：", "Exit country: "},
        {"未知（ipinfo 不通）", "unknown (ipinfo unreachable)"},
        {"WebRTC：Android App 无浏览器 WebRTC，不适用", "WebRTC: browser-only; not applicable to an Android app"},
        {"建议：IPv6 可达时在 NetProxy 里确认 IPv6 组与路由接管生效；DNS 失败先查分流规则。", "Hint: if IPv6 is reachable, make sure the IPv6 group and routing are active in NetProxy; for DNS failures check split rules first."},
        {"VPN 通道检查", "VPN channel check"},
        {"系统网络：VPN ", "System networks: VPN "},
        {" 个，物理网络 ", " , physical "},
        {"tun 网卡数量：", "tun interfaces: "},
        {"发现多个 tun：可能有其他 VPN/加速器同时占用通道，NetProxy 会被挤掉。建议先停掉另一个 VPN 再开鲸鱼代理。", "Multiple tun interfaces: another VPN or accelerator may be taking the VPN slot. Stop the other VPN before starting FeiyuNetProxy."},
        {"只有一个 tun：当前正常。", "Only one tun: normal."},
        {"VPN 通道被占用而 NetProxy 未就绪：多半是别的 VPN 在抢，关掉它再看状态。", "VPN slot held while NetProxy is not ready: likely another VPN; turn it off and check again."},
        {"读网络状态失败：", "Failed to read network state: "},
        {"说明：Android 同时只允许一个 VPN，游戏加速器与其他代理会互相踢。", "Note: Android allows one VPN at a time; accelerators and other proxies will kick each other."},
        {"读不到 Auto 组节点（服务未就绪或配置不可读）", "Cannot read Auto nodes (service not ready or config unreadable)"},
        {" 个（到期/流量/官网，建议停用）", " (expired/traffic/official; disable them)"},
        {"有效节点 ", "valid nodes "},
        {"伪节点 ", "fake nodes "},
        {"：最快 ", ": fastest "},
        {"延迟前 5：", "Top 5 latency: "},
        {"未测速", "untested"},
        {"还没填 WebDAV 地址", "WebDAV URL is empty"},
        {"已上传到 WebDAV（HTTP ", "Uploaded to WebDAV (HTTP "},
        {"上传失败：HTTP ", "Upload failed: HTTP "},
        {"下载失败：HTTP ", "Download failed: HTTP "},
        {"已从 WebDAV 拉取并导入", "Fetched from WebDAV and imported"},
        {"读不到连接列表（Clash API 不可用或服务未就绪）", "Cannot read connections (Clash API unavailable or service not ready)"},
        {"当前没有活动连接", "No active connections"},
        {"当前连接 ", "Connections: "},
        {"近 7 天节点体验分", "Node experience score (7 days)"},
        {"（近 7 天还没有样本）", "(no samples in the last 7 days)"},
        {" · 成功 ", " · ok "},
        {" · 平均 ", " · avg "},
        {"本周小结：共 ", "This week: "},
        {" 条样本；", " samples; "},
        {"体验最好的是 ", "best: "},
        {"样本还不够下结论。", "not enough samples yet."},
        {"还没有体验样本。点「测一次」或正常使用后会慢慢积累。", "No experience samples yet. Tap Probe now or just use the app; samples accumulate over time."},
        {" 失败 ", " failed "},
        {"，换一个节点试试", " , try another node"},
        {"失败率偏高（", "high failure rate ("},
        {"），让它降温", "), cool it down"},
        {"建议：优先用 ", "Suggestion: prefer "},
        {"（体验分 ", " (score "},
        {"样本还不够，先点「测一次」或者正常用一阵，副驾才有话可说。", "Not enough samples yet; tap Probe now or use the app for a while."},
        {"\n点「采纳建议」会把 Speed 切到上面推荐节点。", "\nAdopting the suggestion switches Speed to the recommended node."},
        {"还没有推荐节点，先看一次副驾建议", "No recommended node yet; run copilot first"},
        {"已把 Speed 切到 ", "Speed switched to "},
        {"切换失败：", "Switch failed: "},
        {"支持键：\n", "Supported keys:\n"},
        {"动作为 proxy_on / proxy_off / game_on / game_off", "actions: proxy_on / proxy_off / game_on / game_off"},
        {"服务=", "Service="},
        {"；出口=", "; exit="},
        {"；暂停=", "; paused="},
        {"；游戏模式=", "; game mode="},
        {"root 不可用或未授权", "root unavailable or not granted"},
        {"代理处于暂停状态（先清暂停再启动）", "Proxy is paused (clear pause before starting)"},
        {"服务不在 ready 状态（", "Service is not ready ("},
        {"运行日志已被关闭（排查问题时可先打开）", "Runtime logging is off (turn it on while troubleshooting)"},
        {"Auto 组未知（NetProxy 可能未加载完）", "Auto group unknown (NetProxy may still be loading)"},
        {"后台脚本版本未知（点一次安装 / 更新后台组件）", "Script version unknown (tap Install / update components once)"},
        {"最近日志里失败/错误行较多（", "Many failures/errors in recent logs ("},
        {"没看到明显问题。", "No obvious problem found."},
        {"发现：\n建议一步：", "Findings:\nNext step: "},
        {"清暂停并重启 NetProxy（自修复）", "Clear pause and restart NetProxy (self-repair)"},
        {"重启 NetProxy 服务", "Restart NetProxy service"},
        {"看最近日志定位", "Check recent logs"},
        {"说点什么：开代理、关代理、游戏模式开、切到香港、诊断、体检、测速、节点画像、回滚、最优", "Type a command: proxy on, proxy off, game mode on, switch Hong Kong, diagnose, drill, probe, node profile, rollback, optimal"},
        {"没听懂。可以试：开代理 / 关代理 / 游戏模式开 / 切到香港 / 诊断 / 测速 / 节点画像 / 回滚 / 最优", "Did not understand. Try: proxy on / proxy off / game mode on / switch Hong Kong / diagnose / probe / node profile / rollback / optimal"},
        {"执行失败：", "Execution failed: "},
        {"生成失败：", "Generate failed: "},
        {"不是鲸鱼代理分享码（应以 FY1. 开头）", "Not a FeiyuNetProxy share code (must start with FY1.)"},
        {"分享码格式不对", "Bad share code format"},
        {"校验失败：分享码可能被截断或改坏", "Checksum failed: the code may be truncated or corrupted"},
        {"已导入：规则", "Imported: rules"},
        {"、定时", "; schedules"},
        {"、AI 记忆", "; AI memory"},
        {"、游戏列表", "; game list"},
        {"找不到快照：", "Snapshot not found: "},
        {"已还原快照 ", "Restored snapshot "},
        {"ID 不合法", "Invalid ID"},
        {"还没有事务快照", "No snapshots yet"},
        {"Auto 已补空闲回收；", "Auto idle timeout set; "},
        {"auto_start 字段缺失且写入失败；", "auto_start missing and write failed; "},
        {"auto_start 已开启；", "auto_start enabled; "},
        {"Auto 已补伪节点排除；", "Auto fake-node exclusion added; "},
        {"事务快照 ", "Snapshot "},
        {"netproxy.json 解析失败；", "netproxy.json parse failed; "},
        {"Auto 已补测速间隔；", "Auto test interval set; "},
        {"auto_start 已补开；", "auto_start turned on; "},
        {"netproxy.json 不可读；", "netproxy.json unreadable; "},
        {"（耗时 ", "(took "},
        {"auto_start 写入失败；", "auto_start write failed; "},
        {"Auto 已补容差；", "Auto tolerance set; "},
        {"auto_start 已开；", "auto_start on; "},
        {" 条 · ", " entries · "},
        {"打开 FeiyuNetProxy：更多功能 → 检查更新，查看更新说明并可下载", "Open FeiyuNetProxy: More → Check updates to read the notes and download"},
        {"（GitHub API 限流，稍后再试或打开发布页）", "(GitHub API rate-limited; try later or open the releases page)"},
        {"…差异过多，只列前 30 处", "…too many differences, showing first 30"},
        {"），去点一次「安装 / 更新后台组件」", "), tap Install / update components once"},
        {" → 新 ", " → new "},
        {"行数：旧 ", "Lines: old "},
        {" 行到 ", " lines to "},
        {"确认添加", "Confirm add"},
        {"已存在", "Exists"},
        {"未找到", "Not found"},
        {"已添加", "Added"},
        {"已删除", "Removed"},
        {"后台脚本 v", "Script v"},
        {"记录于 ", "Recorded at "},
        {" 个包名", " packages"},
        {"日本", "JP"},
        {"在跑", "running"},
        {"韩国", "KR"},
        {"套餐", "plan"},
        {"东京", "Tokyo"},
        {"未在跑", "not running"},
        {"其他", "Other"},
        {"香港", "Hong Kong"},
        {"缺失", "missing"},
        {"读不到", "unavailable"},
        {"台湾", "Taiwan"},
        {"新加坡", "Singapore"},
        {"流量", "traffic"},
        {"到期", "expired"},
        {"美国", "US"},
        {"官网", "official"},
        {"剩余", "remaining"},
        {" 个；", " present; "},
        {" 个\\n", " present\\n"},
        {" 个；伪节点 ", " present; fake nodes "},
        {"   手动重启也失败：", "   Manual restart also failed: "},
        {"   已手动重启，请刷新状态确认", "   Manually restarted; refresh to confirm"},
        {"配置修复完成：", "Config repair done: "},
        {"Play 分流完整；", "Play split OK; "},
        {"IPv6 路由规则正常；", "IPv6 routing OK; "},
        {"IPv6 路由规则未找到（需定点处理）；", "IPv6 routing missing (needs manual fix); "},
        {"IPv6 组正常；", "IPv6 group OK; "},
        {"IPv6 组缺失（需定点处理）；", "IPv6 group missing (needs manual fix); "},
        {"Auto 组缺失（需定点处理）；", "Auto group missing (needs manual fix); "},
        {"sing-box 配置解析失败；", "sing-box config parse failed; "},
        {"sing-box 配置不可读；", "sing-box config unreadable; "},
        {" 个 DoH/策略=", " DoH servers, strategy="},
        {"已重启载入配置；", "Restarted to load config; "},
        {"已清暂停、重启 NetProxy 并拉起守护", "pause cleared, NetProxy restarted and guard started"},
        {"已应用最优配置：", "Optimal setup applied: "},
        {"Proxy=Auto，Speed=", "Proxy=Auto, Speed="},
        {"保持不变", "unchanged"},
        {"，游戏锁定已清除", ", game lock cleared"},
        {"（事务快照 ", " (snapshot "},
        {"配置修复失败：", "Config repair failed: "},
        {"最优配置失败：", "Optimal setup failed: "},
        {"出口 IPv4：", "Exit IPv4: "},
        {"出口国家/地区：", "Exit country/region: "},
        {"节点地区：", "Node region: "},
        {"（与出口 ", " (vs exit "},
        {"（与出口一致）", " (matches exit)"},
        {" 不一致，可能走了别的出口）", " differs, possibly another exit)"},
        {"系统网络：", "System network: "},
        {" · 系统 DNS ", " · system DNS "},
        {"需注意：", "Attention: "},
        {"隐私泄漏体检 · 未见明显异常", "Privacy leak check · no obvious anomaly"},
        {"隐私泄漏体检 · 发现 ", "Privacy leak check · found "},
        {" 项需注意", " issue(s) to check"},
        {"马来西亚", "Malaysia"},
        {"德国", "Germany"},
        {"法国", "France"},
        {"加拿大", "Canada"},
        {"英国", "UK"},
        {"荷兰", "Netherlands"},
        {"澳大利亚", "Australia"},
        {"主机名不合法", "Invalid hostname"},
        {"域名不合法", "Invalid domain"},
        {"DNS 对照 · ", "DNS compare · "},
        {"系统解析：", "System resolution: "},
        {"系统解析：失败（", "System resolution: failed ("},
        {"DoH：失败或无 A 记录", "DoH: failed or no A record"},
        {"DoH：", "DoH: "},
        {"URL 为空", "URL is empty"},
        {"HTTP 探测失败：", "HTTP probe failed: "},
        {"专家网络诊断", "Expert network diagnosis"},
        {"条件规则为空", "Conditional rules are empty"},
        {"无结果", "no result"},
        {"，但没找到 Magisk 或 KernelSU，请手动在管理器里安装", ", but Magisk/KernelSU was not found; install it manually in the manager"},
        {" 重启生效后可再检查内核版本。", " Re-check the kernel version after reboot."},
        {" 字节）", " bytes)"},
        {"更新失败：模块包不完整（", "Update failed: incomplete module zip ("},
        {" 的模块包", " module package"},
        {"模块已下载到 ", "Module downloaded to "},
        {"更新失败：下载 HTTP ", "Update failed: download HTTP "},
        {"更新失败：没找到 NetProxy ", "Update failed: no download for NetProxy "},
        {" 已安装（", " installed ("},
        {"更新失败：查不到 NetProxy 最新版本", "Update failed: cannot find the latest NetProxy version"},
        {"更新失败：", "Update failed: "},
        {"网络信息\\n", "Network info\\n"},
        {"当前链路：", "Active link: "},
        {"WiFi ", "WiFi "},
        {"蜂窝 ", "cellular "},
        {"以太网 ", "Ethernet "},
        {"未知", "unknown"},
        {"系统 DNS：", "System DNS: "},
        {"网络域：", "Network domains: "},
        {"MTU：", "MTU: "},
        {"读取网络信息失败\\n", "Failed to read network info\\n"},
        {" · 暂停=", " · paused="},
        {" · 出口=", " · exit="},
        {"FeiyuNetProxy ", "FeiyuNetProxy "},
        {" · 诊断包\\n", " · diagnostics\\n"},
        {"时间：", "Time: "},
        {"内核：", "Kernel: "},
        {"===== 诊断 =====", "===== Diagnose ====="},
        {"===== 隐私 =====", "===== Privacy ====="},
        {"===== VPN =====", "===== VPN ====="},
        {"===== 延迟 =====", "===== Delays ====="},
        {"===== 日志尾部 =====", "===== Log tail ====="},
        {"诊断包已导出：", "Diagnostics exported: "},
        {"导出失败：", "Export failed: "},
        {"帮我做一次专家网络体检", "Run an expert network check"},
        {"专家体检", "Expert check"},
    };

    static {
        EN.put("鲸鱼代理", "FeiyuNetProxy");
        EN.put("深海巡航 · 游戏模式 · 自动选路", "Abyss cruise · Game mode · Smart route");
        EN.put("鲸鱼娘 · 溟月   ·   点击看形象署名", "Whale Girl · Mingyue   ·   Tap for credits");
        EN.put("✦ 鲸鱼娘 · AI 管家", "✦ Whale Girl · AI Butler");
        EN.put("运行状态", "Runtime status");
        EN.put("代理服务", "Proxy service");
        EN.put("出口节点", "Exit node");
        EN.put("游戏守护", "Game monitor");
        EN.put("暂停状态", "Pause state");
        EN.put("当前前台", "Foreground app");
        EN.put("游戏模式", "Game mode");
        EN.put("代理服务", "Proxy service");
        EN.put("游戏模式", "Game mode");
        EN.put("自动识别游戏，进入后锁低延迟；大流量下载切最快节点，下载完自动切回。",
                "Auto-detect games; pin a low-latency node in game, switch to the fastest node on downloads, then back.");
        EN.put("关闭后所有流量直连，后台守护会暂停自动重启", "All traffic goes direct; the guard stops auto-restarting");
        EN.put("关闭代理", "Proxy off");
        EN.put("开启代理", "Proxy on");
        EN.put("游戏列表", "Game list");
        EN.put("系统分类自动识别；已识别游戏无需配置", "Auto-detected by system category; no setup needed");
        EN.put("自动识别已关，只识别列表内游戏", "Auto-detect off; only listed games are recognized");
        EN.put("包名，如 com.roblox.client", "Package, e.g. com.roblox.client");
        EN.put("添加", "Add");
        EN.put("选择", "Pick");
        EN.put("后台组件", "Backend components");
        EN.put("安装或更新守护、自动游戏模式与提示辅助", "Install/update guard, game auto mode and toast helper");
        EN.put("root 权限", "Root access");
        EN.put("检测中", "Checking");
        EN.put("已授权", "Granted");
        EN.put("未授权 / 不可用", "Not granted / unavailable");
        EN.put("请求 root 授权", "Request root");
        EN.put("保存运行日志", "Save runtime logs");
        EN.put("关闭后不再写 game-auto.log 与 netproxy-guard.log", "No further writes to game-auto.log / netproxy-guard.log");
        EN.put("安装 / 更新后台组件", "Install / update components");
        EN.put("启动守护", "Start guard");
        EN.put("刷新状态", "Refresh status");
        EN.put("自修复", "Self-repair");
        EN.put("配置修复", "Config repair");
        EN.put("会检查并修正 auto_start、Auto 组 block/伪节点，随后重启 NetProxy；不会重置 DNS、IPv6 或分流规则。继续吗？",
                "Checks/fixes auto_start and Auto-group block/fake nodes, then restarts NetProxy. DNS, IPv6 and routing rules are not reset. Continue?");
        EN.put("最近输出", "Last output");
        EN.put("等待操作", "Idle");
        EN.put("打开运行日志", "Open runtime logs");
        EN.put("使用提示", "Usage tips");
        EN.put("1. 首次使用先点「安装 / 更新后台组件」；临时 root 重启后需要重新授权。",
                "1. First run: tap Install / update components. Temporary root needs re-authorization after a reboot.");
        EN.put("2. 关闭「自动识别游戏」后只认游戏列表；列表可输入包名，也可点「选择」从已安装应用添加。",
                "2. Turning off Auto-detect limits recognition to the game list; type a package or tap Pick.");
        EN.put("3. 关闭「自动选择最快节点」后，Speed 节点在 NetProxy 里手选；Auto 仍由 URLTest 自动选。",
                "3. Turning off Auto-pick leaves Speed selection manual in NetProxy; Auto still uses URLTest.");
        EN.put("4. 快捷设置里可添加「代理开关」「游戏模式」磁贴；桌面长按可添加鲸鱼代理小组件。",
                "4. Add the Proxy / Game mode Quick Settings tiles; long-press the home screen for the widget.");
        EN.put("5. 关闭「保存运行日志」后守护不再写日志；日志页可把异常转发给 AI 管家，管家自修复默认开启；AI 对话与状态摘要会发给模型接口。",
                "5. Logging off stops daemon logs. From the log page you can forward errors to the AI butler; self-repair is on by default. AI chat sends prompts and state summaries to your model endpoint.");
        EN.put("自动识别游戏", "Auto-detect games");
        EN.put("关闭后只识别游戏列表里的应用", "Off: only apps in the game list are recognized");
        EN.put("自动选择最快节点", "Auto-pick fastest node");
        EN.put("关闭后保留手动选择的 Speed 节点", "Off: keep your manual Speed node");
        EN.put("已关闭 · 跟随 Auto", "Off · following Auto");
        EN.put("已开启 · 节点已固定", "On · node pinned");
        EN.put("已关闭", "Off");
        EN.put("已开启", "On");
        EN.put("运行中", "Running");
        EN.put("未运行", "Not running");
        EN.put("已暂停", "Paused");
        EN.put("启动中", "Starting");
        EN.put("停止中", "Stopping");
        EN.put("启动失败", "Start failed");
        EN.put("未就绪", "Not ready");
        EN.put("状态未知", "Unknown");
        EN.put("未安装 / 不可用", "Not installed / unavailable");
        EN.put("已手动暂停", "Manually paused");
        EN.put("正常", "OK");
        EN.put("本应用", "This app");
        EN.put("Auto（自动）", "Auto");
        EN.put("游戏模式已开启", "Game mode on");
        EN.put("游戏模式已关闭", "Game mode off");
        EN.put("游戏模式已在运行", "Game mode already running");
        EN.put("游戏模式已是开启", "Game mode already on");
        EN.put("游戏模式已是关闭", "Game mode already off");
        EN.put("自动识别：开", "Auto-detect: on");
        EN.put("自动识别：关（只认列表）", "Auto-detect: off (list only)");
        EN.put("自动选节点：开", "Auto node: on");
        EN.put("自动选节点：关", "Auto node: off");
        EN.put("运行日志：开", "Runtime logs: on");
        EN.put("运行日志：关", "Runtime logs: off");
        EN.put("运行日志已打开", "Runtime logs on");
        EN.put("运行日志已关闭", "Runtime logs off");
        EN.put("自修复未开启", "Self-repair is off");
        EN.put("已清除代理暂停标志", "Proxy pause cleared");
        EN.put("已重启 NetProxy 服务", "NetProxy restarted");
        EN.put("已清除暂停、重启 NetProxy 并拉起守护", "Cleared pause, restarted NetProxy and started guard");
        EN.put("运行日志", "Runtime logs");
        EN.put("游戏模式日志", "Game mode log");
        EN.put("代理守护日志", "Proxy guard log");
        EN.put("游戏模式 开/关", "Game mode on/off");
        EN.put("代理 开/关", "Proxy on/off");
        EN.put("保存中 · 只在本机", "Saving · local only");
        EN.put("日志已关闭 · 旧日志仍可查看", "Logging off · old logs still readable");
        EN.put("只在本机", "Local only");
        EN.put("搜索关键词", "Search");
        EN.put("只看异常", "Errors only");
        EN.put("刷新", "Refresh");
        EN.put("复制", "Copy");
        EN.put("分享", "Share");
        EN.put("清空", "Clear");
        EN.put("转发给 AI 管家", "Forward to AI butler");
        EN.put("一键自修复", "Self-repair");
        EN.put("正在配置修复…", "Repairing config…");
        EN.put("配置修复完成：", "Config repair done: ");
        EN.put("配置修复失败：", "Config repair failed: ");
        EN.put("代理守护", "Proxy guard");
        EN.put("暂无日志", "No logs");
        EN.put("没有匹配的日志", "No matching logs");
        EN.put("没有可分享的日志", "Nothing to share");
        EN.put("没有可转发的日志", "Nothing to forward");
        EN.put("已复制当前筛选结果", "Copied filtered logs");
        EN.put("已清空", "Cleared");
        EN.put("清空日志", "Clear log");
        EN.put("清空当前来源的日志文件？此操作不可恢复。", "Clear the selected log file? This cannot be undone.");
        EN.put("分享运行日志", "Share runtime logs");
        EN.put("一键自修复", "Self-repair");
        EN.put("正在配置修复…", "Repairing config…");
        EN.put("配置修复完成：", "Config repair done: ");
        EN.put("配置修复失败：", "Config repair failed: ");
        EN.put("会清除代理暂停标志、重启 NetProxy 并拉起守护，继续吗？", "Clear proxy pause, restart NetProxy and start guard?");
        EN.put("修复", "Repair");
        EN.put("取消", "Cancel");
        EN.put("关闭", "Close");
        EN.put("设置", "Settings");
        EN.put("模型设置", "Model settings");
        EN.put("接口地址（OpenAI 兼容）", "Endpoint (OpenAI-compatible)");
        EN.put("模型", "Model");
        EN.put("API Key（只存本机）", "API Key (local only)");
        EN.put("保存", "Save");
        EN.put("已保存", "Saved");
        EN.put("已配置", "configured");
        EN.put("模型未配置", "Model not configured");
        EN.put("模型未配置 · 点右上角设置", "Model not set · tap Settings");
        EN.put("鲸鱼娘 · 管家", "Whale Girl · Butler");
        EN.put("鲸鱼娘 · AI 管家", "Whale Girl · AI Butler");
        EN.put("鲸鱼娘 · 溟月", "Whale Girl · Mingyue");
        EN.put("鲸鱼娘", "Whale girl");
        EN.put("现在状态", "Status now");
        EN.put("开游戏模式", "Game mode on");
        EN.put("关代理", "Proxy off");
        EN.put("发送", "Send");
        EN.put("对鲸鱼娘说…", "Ask the whale girl…");
        EN.put("鲸鱼娘在线。点右上角「设置」接入模型后，就能直接使唤我。",
                "Whale girl online. Tap Settings to connect a model and put me to work.");
        EN.put("先点右上角「设置」，填模型和 API Key。", "Tap Settings and fill in the model and API Key.");
        EN.put("把运行日志摘要发给管家", "Send recent log summary to butler");
        EN.put("允许 AI 自修复（重启服务 / 清暂停）", "Allow AI self-repair (restart / clear pause)");
        EN.put("现在网络状态怎么样？", "How is the network now?");
        EN.put("帮我打开游戏模式", "Turn on game mode");
        EN.put("把代理关掉", "Turn off the proxy");
        EN.put("请分析这段", "Analyze this ");
        EN.put("，判断有没有问题，能修就修：\n", " log and fix it if needed:\n");
        EN.put("鲸鱼娘运行日志", "Whale Girl runtime logs");
        EN.put("读取应用列表失败：", "Failed to read app list: ");
        EN.put("先点右上角「设置」，接入模型后就能使唤我。", "Set up a model from Settings first.");
        EN.put("需要 root 权限", "Root permission required");
        EN.put("若用的是临时 root，请先取得临时 root。", "For temporary root, obtain it first.");
        EN.put("请求授权", "Request");
        EN.put("稍后", "Later");
        EN.put("重试", "Retry");
        EN.put("知道了", "OK");
        EN.put("确认", "Confirm");
        EN.put("模型设置", "Model settings");
        EN.put("正在读取状态…", "Reading status…");
        EN.put("正在请求 root 授权…", "Requesting root…");
        EN.put("正在复制组件…", "Copying components…");
        EN.put("正在自修复…", "Repairing…");
        EN.put("执行中…", "Working…");
        EN.put("组件已复制", "Components copied");
        EN.put("安装完成", "Install complete");
        EN.put("完成", "Done");
        EN.put("本地控制 · 不上传数据 · 鲸鱼娘署名", "Local control · No upload · Whale girl credit");
        EN.put("本地控制 · 不上传数据 · 鲸鱼娘署名 · v", "Local control · No upload · Whale girl credit · v");
        EN.put("自修复失败：", "Repair failed: ");
        EN.put("操作失败：", "Failed: ");
        EN.put("root 执行失败：", "Root failed: ");
        EN.put("复制失败：", "Copy failed: ");
        EN.put("安装 / 更新后台组件", "Install / update components");
        EN.put("包名格式不对", "Invalid package name");
        EN.put("已经在列表里", "Already in list");
        EN.put("没有可选应用", "No apps available");
        EN.put("还没有游戏，在下方输入包名添加", "No games yet. Add a package below.");
        EN.put("移除游戏", "Remove game");
        EN.put("移除", "Remove");
        EN.put("从自动识别列表中移除 ", "Remove from auto-detect list: ");
        EN.put("选择游戏", "Pick a game");
        EN.put("选择应用", "Pick an app");
        EN.put("需要 root 权限", "Root permission required");
        EN.put("鲸鱼代理需要 root 权限来读取本机 NetProxy 配置、切换代理、管理游戏守护。\n\n点「请求授权」后，请在 root 管理器弹出的窗口中选「允许」。若用的是临时 root，请先取得临时 root。",
                "FeiyuNetProxy needs root to read the local NetProxy config, toggle the proxy and manage the game guard.\n\nTap Request, then allow it in your root manager. Temporary root must be obtained first.");
        EN.put("root 已授权", "Root granted");
        EN.put("root 未授权", "Root not granted");
        EN.put("请在 root 管理器中允许本应用；临时 root 需要先取得权限。然后重试。",
                "Allow this app in your root manager; for temporary root, obtain root first, then retry.");
        EN.put("会写入 /data/adb 并启动守护，需要 root 授权。继续吗？", "Writes to /data/adb and starts the guard; root required. Continue?");
        EN.put("会清除代理暂停、重启 NetProxy 并拉起守护，确认修复吗？", "Clear proxy pause, restart NetProxy and start guard?");
        EN.put("关闭后所有流量直连，后台守护会暂停自动重启。确认关闭吗？", "All traffic will go direct and the guard will stop auto-restarting. Continue?");
        EN.put("关于鲸鱼娘与许可", "Whale girl and license");
        EN.put("关闭后守护停止写入，旧日志仍可查看", "Logging off stops new daemon entries; old logs remain readable");
        EN.put("检查中", "Checking");
        EN.put("语言 / Language", "Language");
        EN.put("正在请求 root 授权…", "Requesting root…");
        EN.put("正在自修复…", "Repairing…");
        EN.put("正在复制组件…", "Copying components…");
        EN.put("读取应用列表失败：", "Failed to read app list: ");
        EN.put("选择应用", "Pick an app");
        EN.put("选择游戏", "Pick a game");
        EN.put("移除游戏", "Remove game");
        EN.put("移除", "Remove");
        EN.put("共享失败", "Share failed");
        EN.put("网络交给我，你玩你的。", "Leave the network to me. Go play.");
        EN.put("游戏跑起来了，节点我盯着。", "Game is on. I'm watching the node.");
        EN.put("守护还没起来，点「启动守护」叫我。", "Guard is not running. Tap Start guard.");
        EN.put("我先打个盹，想用时再叫醒我。", "I'm taking a nap. Wake me when you need me.");
        EN.put("好像还没准备好，点刷新看看？", "Not ready yet. Try refresh?");
        EN.put("未知", "Unknown");
        EN.put("点击看形象署名", "Tap for credits");
        EN.put("一键最优配置", "One-tap optimal setup");
        EN.put("会先备份并检查配置（auto_start、Auto block/伪节点、Play 分流、IPv6/DNS 报告），再清除代理暂停、Proxy 设为 Auto、Speed 设为实测最快节点、清除游戏锁定并拉起守护；不改 DNS/IPv6/分流规则，继续吗？",
                "Back up and check config (auto_start, Auto block/fake nodes, Play routing, IPv6/DNS report), then clear pause, set Proxy=Auto, Speed=fastest, clear game lock and start guard; DNS/IPv6/routing rules are not reset. Continue?");
        EN.put("正在应用最优配置…", "Applying optimal setup…");
        EN.put("最优配置失败：", "Optimal setup failed: ");
        EN.put("点一下切换，长按拖动可调整", "Tap to toggle · drag to resize");
        EN.put("应用记录", "App actions");
        EN.put("6. 「一键最优配置」先做安全配置修复，再把 Proxy 设为 Auto、Speed 设为最快节点并拉起守护；「配置修复」只做配置检查修复。",
                "6. One-tap optimal setup first runs safe config repair, then sets Proxy=Auto, Speed=fastest and starts the guard; Config repair only checks/fixes config.");
        EN.put("7. 配置修复写入前先备份 .bak；DNS、IPv6、分流规则只报告状态，不重置。日志页新增「应用记录」，可查看配置修复与最优配置动作。",
                "7. Config repair backs up to .bak before writing; DNS, IPv6 and routing rules are reported, never reset. The log page has an App actions source for repair/optimal actions.");
        EN.put("代理开关", "Proxy switch");
        EN.put("代理已开", "Proxy on");
        EN.put("代理已关", "Proxy off");
        EN.put("游戏模式开", "Game on");
        EN.put("游戏模式关", "Game off");
        EN.put("鲸鱼娘 · 溟月   ·   点击看形象署名", "Whale Girl · Mingyue   ·   Tap for credits");
        EN.put("分享失败", "Share failed");
        EN.put("是", "Yes");
        EN.put("否", "No");
        EN.put("开", "On");
        EN.put("关", "Off");
        EN.put("8. 「更多功能」里有条件自动切换（WiFi/蜂窝、夜间时段、低电量）、分应用直连、节点延迟历史、游戏列表导出导入、一键回滚与配置对比、检查更新；规则保存后守护每 30 秒检查一次。",
                "8. More features include condition rules (Wi-Fi/cellular, night window, low battery), per-app direct, delay history, game list export/import, rollback and config diff, update check; rules are checked every 30 s by the daemon.");
        EN.put("9. 守护掉线会发通知并尝试自动拉起；状态读不到时到「更多功能 → 状态缓存」看上次成功状态与时间。装了新包要点一次「安装 / 更新后台组件」，后台脚本才会换新（脚本版本显示在「更多功能 → 脚本版本」）。",
                "9. A notification fires if the guard stops, and it is restarted automatically when root is available; see the last good state in More → State cache when the API is unreadable. Tap Install/update components after upgrading so the scripts refresh (version shown in More → Script version).");
        EN.put("10. AI 管家可以说「记住……」存偏好、说「23 点关代理」设定时；「一键回滚配置」会先把当前配置存为 .cur 再用 .bak 覆盖并重启 NetProxy。",
                "10. Ask the butler to remember preferences or schedule actions like \"turn proxy off at 23:00\"; one-tap rollback saves the current files as .cur, restores .bak and restarts NetProxy.");
        EN.put("一键最优", "Optimize");
        EN.put("看日志", "Logs");
        EN.put("条件规则已启用", "Condition rules enabled");
        EN.put("条件规则已停用", "Condition rules disabled");
        EN.put("对话已清空。", "Conversation cleared.");
        EN.put("没有日志", "No logs");
        EN.put("自修复未开启", "AI self-repair is off");
        EN.put("现在状态", "Current status");
        EN.put("开游戏模式", "Game mode on");
        EN.put("关代理", "Proxy off");
        EN.put("模型未配置 · 点右上角设置", "No model set · tap Settings");
        EN.put("开发者", "Developer");
        EN.put("默认关闭。开启后可手动改配置与规则，改前自动备份 .bak。",
                "Off by default. When on, you can edit config and rules; a .bak backup is made first.");
        EN.put("开发者模式", "Developer mode");
        EN.put("已关闭", "Off");
        EN.put("已开启 · 可改配置与规则", "On · config and rules editable");
        EN.put("编辑 netproxy.json", "Edit netproxy.json");
        EN.put("先备份 .bak，写回后重启 NetProxy", "Backs up .bak, writes back, restarts NetProxy");
        EN.put("编辑 sing-box 配置", "Edit sing-box config");
        EN.put("路由规则、出站与 DNS 都在这里", "Routing rules, outbounds and DNS live here");
        EN.put("编辑条件自动切换规则", "Edit condition rules");
        EN.put("直接改规则文本并启用", "Edit and enable rule text directly");
        EN.put("清空定时任务", "Clear schedules");
        EN.put("移除所有已设定时", "Remove all scheduled actions");
        EN.put("清空延迟历史", "Clear delay history");
        EN.put("清掉节点降温记录", "Remove node cooling records");
        EN.put("开启开发者模式", "Enable developer mode");
        EN.put("开启后可手动修改 netproxy.json、sing-box 配置与条件规则，改前会备份 .bak 并重启 NetProxy；改错可能导致断网。确定开启吗？",
                "Editing netproxy.json, sing-box config and condition rules is allowed; each save backs up .bak and restarts NetProxy. A mistake can cut your network. Enable?");
        EN.put("开发者模式已开启", "Developer mode on");
        EN.put("开发者模式已关闭", "Developer mode off");
        EN.put("先开启开发者模式", "Enable developer mode first");
        EN.put("读取配置…", "Reading config…");
        EN.put("读不到配置", "Cannot read config");
        EN.put("保存配置", "Saving config");
        EN.put("保存前会备份 .bak 并重启 NetProxy；改错会导致断网，请确认 JSON 合法。",
                "Saving backs up .bak and restarts NetProxy. A mistake can cut your network — make sure the JSON is valid.");
        EN.put("定时任务已清空", "Schedules cleared");
        EN.put("延迟历史已清空", "Delay history cleared");
        EN.put("条件规则已写入", "Condition rules written");
        EN.put("开发者模式未开启", "Developer mode is off");
        EN.put("写入失败：", "Write failed: ");
        EN.put("内容为空，没有写入", "Empty content, nothing written");
        EN.put("正在获取模型列表…", "Loading models…");
        EN.put("▾ 选择模型（自动获取，也可手动改上面的输入框）", "▾ Pick model (auto-fetched; you can still type above)");
        EN.put("选择模型", "Pick a model");
        EN.put("没拿到列表", "Could not load the list");
        EN.put("可先用下面的常用模型，或手动填上面的输入框", "Use a common model below, or type in the field above");
        EN.put("先填接口地址与 API Key", "Fill in the base URL and API Key first");
        EN.put("关闭后只认下方游戏列表", "When off, only the game list below is used");
        EN.put("关闭后 Speed 节点在 NetProxy 里手选", "When off, pick the Speed node manually in NetProxy");
        EN.put("待检测", "Checking");
        EN.put("条件自动切换 · 分应用直连 · 延迟历史 · 导入导出 · 回滚与对比 · 更新检查 · 开发者",
                "Condition rules · Per-app direct · Delay history · Import/export · Rollback & diff · Update check · Developer");
        EN.put("全部应用", "All apps");
        EN.put("仅游戏", "Games only");
        EN.put("选择游戏 / 应用", "Pick a game / app");
        EN.put("没有可显示的应用", "No apps to show");
        EN.put("首次启动 · 权限检查", "First launch · permissions");
        EN.put("鲸鱼代理需要以下权限才能正常工作；现在授权或稍后到「更多功能 → 权限管理」再处理。",
                "FeiyuNetProxy needs the following permissions. Grant them now, or later in More → Permissions.");
        EN.put("去授权", "Grant");
        EN.put("稍后", "Later");
        EN.put("权限管理", "Permissions");
        EN.put("查看通知、root 与采集权限并重新申请", "Check notification, root and query permissions, re-request");
        EN.put("请求通知权限", "Request notifications");
        EN.put("请求 root 授权", "Request root");
        EN.put("关闭", "Close");
        EN.put("正在请求 root…", "Requesting root…");
        EN.put("root 已授权", "Root granted");
        EN.put("root 未授权", "Root not granted");
        EN.put("通知权限已授权", "Notification permission granted");
        EN.put("通知权限未授权", "Notification permission denied");
        EN.put("搜索应用名称或包名", "Search app name or package");
        EN.put("读取应用列表…", "Loading app list…");
        EN.put("没有可选的非系统应用", "No non-system apps available");
        EN.put("已经在列表里", "Already in the list");
        EN.put("已添加", "Added");
        EN.put("确认添加（0）", "Add selected (0)");
        EN.put("先勾选要添加的应用", "Tick the apps to add first");
        EN.put("已加入 ", "Added ");
        EN.put(" 项", " items");
        EN.put("节点面板", "Nodes");
        EN.put("查看 Auto 组节点与延迟，点选切换 Speed / Proxy", "View Auto nodes and latency; tap to set Speed / Proxy");
        EN.put("导出设置", "Export settings");
        EN.put("规则、定时、AI 记忆与开关导出到 netproxy-settings.json", "Export rules, schedules, AI memory and switches to netproxy-settings.json");
        EN.put("导入设置", "Import settings");
        EN.put("从 netproxy-settings.json 读回设置", "Restore settings from netproxy-settings.json");
        EN.put("会从 netproxy-settings.json 读回规则、定时、AI 记忆与开关，继续吗？",
                "This restores rules, schedules, AI memory and switches from netproxy-settings.json. Continue?");
        EN.put("读取节点列表…", "Loading nodes…");
        EN.put("读不到节点列表（NetProxy 未运行或 API 不可用）", "Cannot read nodes (NetProxy not running or API unavailable)");
        EN.put("当前 Speed=", "Current Speed=");
        EN.put("切换节点", "Switching node");
        EN.put("切换失败：", "Switch failed: ");
        EN.put("设置已导入", "Settings imported");
        EN.put("设为 Speed 节点", "Set as Speed node");
        EN.put("设为 Proxy 节点", "Set as Proxy node");
        EN.put("切换 Speed", "Switching Speed");
        EN.put("切换 Proxy", "Switching Proxy");
        EN.put("刷新", "Refresh");
        EN.put("当前 Speed=", "Current Speed=");
        EN.put("未设", "not set");
        EN.put("保持不变", "unchanged");
        EN.put("未知动作", "unknown action");
        EN.put("代理已关闭", "Proxy off");
        EN.put("代理已开启", "Proxy on");
        EN.put("读不到当前节点", "Cannot read current node");
        EN.put("Auto 还没选出节点", "Auto has not picked a node yet");
        EN.put("已清暂停、重启 NetProxy 并拉起守护", "Cleared pause, restarted NetProxy and started the guard");
        EN.put("无法创建目录", "Cannot create directory");
        EN.put("代理已手动暂停", "Proxy paused manually");
        EN.put("[超时]", "[timeout]");
        EN.put("系统无需", "Not required on this system");
        EN.put("未授权", "Not granted");
        EN.put("已授权", "Granted");
        EN.put("通知权限已授权", "Notification permission granted");
        EN.put("通知权限未授权", "Notification permission denied");
        EN.put("通知权限：", "Notification permission: ");
        EN.put("root 权限：", "Root permission: ");
        EN.put("应用列表：", "App list: ");
        EN.put("网络状态/前台识别：", "Network state / foreground: ");
        EN.put("应用列表：已声明 QUERY_ALL_PACKAGES（安装即可见）", "App list: QUERY_ALL_PACKAGES declared (visible after install)");
        EN.put("网络状态/前台识别：随 root 可用", "Network state / foreground: available with root");
        EN.put("读不到 NetProxy 配置", "Cannot read NetProxy config");
        EN.put("NetProxy 配置里没有 api 段", "NetProxy config has no api section");
        EN.put("NetProxy 配置里没有 API 密钥", "NetProxy config has no API secret");
        EN.put("NetProxy 还未就绪", "NetProxy is not ready yet");
        EN.put("已重启载入配置；", "Restarted to load config; ");
        EN.put("所有地址都失败", "All addresses failed");
        EN.put("已选择", "selected");
        EN.put("正在读取状态…", "Reading state…");
        EN.put("检查中", "Checking");
        EN.put("运行中", "Running");
        EN.put("已暂停", "Paused");
        EN.put("已关闭", "Off");
        EN.put("未就绪", "Not ready");
        EN.put("状态未知", "State unknown");
        EN.put("启动中", "Starting");
        EN.put("停止中", "Stopping");
        EN.put("正在请求 root 授权…", "Requesting root…");
        EN.put("正在应用最优配置…", "Applying optimal setup…");
        EN.put("正在自修复…", "Self-repairing…");
        EN.put("正在配置修复…", "Repairing config…");
        EN.put("正在复制组件…", "Copying components…");
        EN.put("组件已复制", "Components copied");
        EN.put("执行中…", "Running…");
        EN.put("完成", "Done");
        EN.put("允许 AI 开关代理与游戏模式、切节点", "Allow AI to toggle proxy/game mode and switch nodes");
        EN.put("允许 AI 改自动开关、条件规则与游戏列表", "Allow AI to change auto switches, condition rules and game list");
        EN.put("允许 AI 高级操作（规则全文、直连应用、导入导出、开发者模式）", "Allow AI advanced ops (rules text, direct apps, import/export, dev mode)");
        EN.put("网络操作未授权", "Network actions not allowed");
        EN.put("规则与列表操作未授权", "Rules/list actions not allowed");
        EN.put("高级操作未授权", "Advanced actions not allowed");
        EN.put("读不到节点列表", "Cannot read node list");
        EN.put("已加入游戏列表：", "Added to game list: ");
        EN.put("已在游戏列表：", "Already in game list: ");
        EN.put("已移出游戏列表：", "Removed from game list: ");
        EN.put("没有这个包名", "No such package");
        EN.put("写入失败", "Write failed");
        EN.put("开发者模式已开启", "Developer mode on");
        EN.put("开发者模式已关闭", "Developer mode off");
        EN.put("条件规则已写入", "Condition rules written");
        EN.put("条件规则已启用", "Condition rules enabled");
        EN.put("条件规则已停用", "Condition rules disabled");
        EN.put("定时任务已清空", "Schedules cleared");
        EN.put("延迟历史已清空", "Delay history cleared");
        EN.put("记住了", "Noted");
        EN.put("没有日志", "No logs");
        EN.put("操作失败：", "Action failed: ");
        EN.put("Proxy 已切到 ", "Proxy switched to ");
        EN.put("Speed 已切到 ", "Speed switched to ");
        EN.put("展开全部（", "Show all (");
        EN.put(" 条）", " tips)");
        EN.put("收起提示", "Collapse tips");
        EN.put("1. 首次启动先看权限检查，通知与 root 按需授权；之后随时可在「更多功能 → 权限管理」查看状态并重新申请。",
                "1. On first launch check permissions: grant notifications and root as needed; revisit them anytime in More → Permissions.");
        EN.put("2. 首次使用先点「安装 / 更新后台组件」；临时 root 重启后需要重新授权，装新包也要再点一次才会换脚本。",
                "2. First use: tap Install / update components. Temporary root needs re-granting after reboot, and a new APK needs the button again to update scripts.");
        EN.put("3. 关闭「自动识别游戏」后只认游戏列表；列表可输入包名，也可点「选择」从已安装应用多选添加，支持搜索与全部/仅游戏切换。",
                "3. With Auto-detect off only the game list counts; type a package or tap Pick to multi-select installed apps, with search and All/Games filter.");
        EN.put("4. 关闭「自动选择最快节点」后，Speed 节点在 NetProxy 里手选；Auto 仍由 URLTest 自动选。",
                "4. With Auto-pick off, choose the Speed node manually in NetProxy; Auto still uses URLTest.");
        EN.put("5. 『更多功能 → 节点面板』可看 Auto 组节点的实测延迟，点节点可设为 Speed 或 Proxy 节点，右上角可刷新。",
                "5. More → Nodes shows measured latency for Auto nodes; tap a node to set it as Speed or Proxy, and refresh from the top right.");
        EN.put("6. 「一键最优配置」先做安全配置修复，再把 Proxy 设为 Auto、Speed 设为最快节点并拉起守护；「配置修复」只做配置检查修复，写入前先备份 .bak。",
                "6. One-tap optimal setup repairs the config, sets Proxy to Auto and Speed to the fastest node, then starts the guard; Config repair only checks and repairs, backing up .bak first.");
        EN.put("7. 快捷设置里可添加「代理开关」「游戏模式」磁贴；桌面长按可添加鲸鱼代理小组件。",
                "7. Add the Proxy and Game mode tiles in Quick settings; long-press the home screen to add the widget.");
        EN.put("8. 「更多功能」里有条件自动切换（WiFi/蜂窝、夜间时段、低电量）、分应用直连、节点延迟历史、游戏列表导出导入、一键回滚与配置对比、检查更新；规则保存后守护每 30 秒检查一次。",
                "8. More has condition rules (WiFi/cellular, night hours, low battery), per-app direct, delay history, game list import/export, rollback and config diff, update check; the guard checks every 30 seconds.");
        EN.put("9. 「导出设置 / 导入设置」把规则、定时、AI 记忆、开发者模式与各开关写到 Download/FeiyuNetProxy/netproxy-settings.json，可随时读回。",
                "9. Export / Import settings writes rules, schedules, AI memory, dev mode and switches to Download/FeiyuNetProxy/netproxy-settings.json and reads them back anytime.");
        EN.put("10. AI 管家可说「记住……」存偏好、说「23 点关代理」设定时、列节点与切节点、增删游戏；权限分三级（模型设置里开关）：网络开关默认开，规则与列表、高级操作默认关，越权会被拒绝。",
                "10. The AI butler can remember preferences, set schedules, list and switch nodes, add or remove games; three permission levels in model settings: network default on, rules/list and advanced default off, and out-of-scope actions are refused.");
        EN.put("11. 关闭「保存运行日志」后守护不再写日志；日志页可把异常转发给 AI 管家；AI 对话与状态摘要会发给模型接口，Key 只存本机。",
                "11. Turning off Save runtime logs stops the guard logging; the log page can forward errors to the AI butler; AI conversations and state summaries go to the model API, and the key stays on this device.");
        EN.put("12. 守护掉线会发通知并尝试自动拉起；状态读不到时到「更多功能 → 状态缓存」看上次成功状态与时间。",
                "12. If the guard drops it notifies and tries to restart; when state is unreadable, check the last good state and time in More → State cache.");
        EN.put("内核版本", "Kernel version");
        EN.put("检查 NetProxy 内核是否有新版本", "Check whether the NetProxy kernel has a new version");
        EN.put("正在检查内核版本…", "Checking kernel version…");
        EN.put("当前内核：", "Current kernel: ");
        EN.put("最新版本：", "Latest: ");
        EN.put("未知", "unknown");
        EN.put("重新检查", "Re-check");
        EN.put(" · 点此查看", " · tap to view");
        EN.put("读不到当前内核版本（NetProxy 未运行或找不到内核）", "Cannot read current kernel version (NetProxy not running or kernel not found)");
        EN.put("检查失败：没拿到最新版本号", "Check failed: no latest version tag");
        EN.put("内核已是最新（", "Kernel is up to date (");
        EN.put("检查失败：", "Check failed: ");
        EN.put("13. 「更多功能 → 内核版本」可检查 NetProxy 内核有没有新版；启动时每 12 小时自动查一次，有新版会在首页横幅提示并发通知。",
                "13. More → Kernel version checks for a newer NetProxy kernel; it checks once every 12 hours on launch and shows a home banner plus a notification when an update exists.");
        EN.put("后台组件有新版本 v", "Backend scripts update: v");
        EN.put("（当前 v", " (current v");
        EN.put("）· 点「安装 / 更新后台组件」", ") · tap Install / update components");
        EN.put("后台组件有更新", "Backend components update");
        EN.put("当前内核比最新发布还新（", "Current kernel is newer than the latest release (");
        EN.put("），无需更新", "), no update needed");
        EN.put("节点选择", "Nodes");
        EN.put("首页", "Home");
        EN.put("更多", "More");
        EN.put("大肥鱼", "Dafeiyu");
        EN.put("日志", "Logs");
        EN.put("外观与主题", "Appearance & theme");
        EN.put("日夜模式与主题色", "Light/dark mode and accent colour");
        EN.put("显示模式", "Display mode");
        EN.put("跟随系统", "Follow system");
        EN.put("白天", "Light");
        EN.put("夜间", "Dark");
        EN.put("主题色", "Accent colour");
        EN.put("青", "Cyan");
        EN.put("紫", "Purple");
        EN.put("粉", "Pink");
        EN.put("绿", "Green");
        EN.put("大肥鱼 · 管家", "Dafeiyu · Butler");
        EN.put("大肥鱼在线。点右上角「设置」接入模型后，就能直接使唤我。",
                "Dafeiyu online. Tap Settings at the top right to connect a model, then just ask.");
        EN.put("大肥鱼图包", "Dafeiyu image pack");
        EN.put("Q 版三视图、壁纸与表情（CC BY-NC-SA 4.0）", "Chibi sheets, wallpapers and memes (CC BY-NC-SA 4.0)");
        EN.put("Q 版大肥鱼三视图 · 鲸鱼娘开源资产库（TreapGoGo / 社区维护）", "Chibi Dafeiyu 3-view sheet · Whale-girl open asset library (TreapGoGo / community)");
        EN.put("Q 版蓝女仆换装参考 · 大肥鱼娘三视图设定集", "Chibi blue maid outfit reference · Dafeiyu 3-view set");
        EN.put("卧室夜景 · dsh-whale-girl-wallpaper（MIT）", "Bedroom night · dsh-whale-girl-wallpaper (MIT)");
        EN.put("书桌夜景 · dsh-whale-girl-wallpaper（MIT）", "Desk night · dsh-whale-girl-wallpaper (MIT)");
        EN.put("书桌学习 · dsh-whale-girl-wallpaper（MIT）", "Desk study · dsh-whale-girl-wallpaper (MIT)");
        EN.put("大肥鱼扫除 · 心脏等分", "Dafeiyu cleaning · 心脏等分");
        EN.put("站立蓝色大肥鱼 · 标准大气吖", "Standing blue Dafeiyu · 标准大气吖");
        EN.put("图片版权归各作者，CC BY-NC-SA 4.0，禁止商用。", "Images belong to their authors, CC BY-NC-SA 4.0, non-commercial only.");
        EN.put("01 代理服务", "01 Service");
        EN.put("02 出口节点", "02 Exit node");
        EN.put("03 游戏守护", "03 Guard");
        EN.put("04 暂停状态", "04 Paused");
        EN.put("05 当前前台", "05 Foreground");
        EN.put("更新日志", "Changelog");
        EN.put("查看最近版本都改了什么", "See what changed in recent versions");
        EN.put("AI 记忆", "AI memory");
        EN.put("查看 AI 记住的偏好", "View preferences the AI remembered");
        EN.put("软件", "Software");
        EN.put("后台组件", "Backend");
        EN.put("内核", "Kernel");
        EN.put("大肥鱼（鲸鱼娘）· 自动选路", "Dafeiyu (whale girl) · Auto route");
        EN.put("溟月 · 点击看署名", "Mingyue · tap for credit");
        EN.put("大肥鱼（鲸鱼娘） · 本地控制 · 不上传数据", "Dafeiyu (whale girl) · Local control · No upload");
        EN.put("已配置", "Configured");
        EN.put("已执行：", "Done: ");
        EN.put("出了点问题：", "Something went wrong: ");
        EN.put("清空对话", "Clear chat");
        EN.put("帮我做一次一键最优配置", "Run one-tap optimal setup");
        EN.put("看看最近的运行日志有没有异常", "Check recent logs for problems");
        EN.put("已设定时：", "Scheduled: ");
        EN.put("对大肥鱼说…", "Ask Dafeiyu…");
        EN.put("服务=", "Service=");
        EN.put("出口=", "Exit=");
        EN.put("游戏=", "Game=");
        EN.put("暂停=", "Paused=");
        EN.put("开", "on");
        EN.put("关", "off");
        EN.put("是", "yes");
        EN.put("否", "no");
        EN.put("下载与源码", "Download & source");
        EN.put("GitHub Releases：APK 与源码压缩包", "GitHub Releases: APK and source zip");
        EN.put("在浏览器打开 Releases", "Open Releases in browser");
        EN.put("打开失败（没有浏览器？）", "Could not open (no browser?)");
        EN.put("当前版本 ", "Current version ");
        EN.put("从 GitHub Releases 检查新版本", "Check GitHub Releases for a newer version");
        EN.put("检查", "Check");
        EN.put("正在检查更新…", "Checking for updates…");
        EN.put("已是最新版本 v", "Already up to date: v");
        EN.put("发现新版本 ", "New version found: ");
        EN.put("（当前版本 v", " (current v");
        EN.put("（无更新说明）", "(No release notes)");
        EN.put("下载完成后在通知栏或 Download/FeiyuNetProxy 里安装；旧签名用户请选 oldkey 包。", "After download, install from the notification or Download/FeiyuNetProxy. Old-signature users should choose the oldkey APK.");
        EN.put("打开发布页", "Open release page");
        EN.put("关闭", "Close");
        EN.put("关于", "About");
        EN.put("版本、开源许可、免责声明与反馈", "Version, licenses, disclaimer and feedback");
        EN.put("开源 · 非商用 · 与 DeepSeek / NetProxy 官方无关", "Open source · Non-commercial · Not affiliated with DeepSeek / NetProxy");
        EN.put("GitHub 仓库", "GitHub repository");
        EN.put("Releases 发布页", "Releases");
        EN.put("问题反馈", "Issues / feedback");
        EN.put("更新日志", "Changelog");
        EN.put("代码 MIT License；图片 CC BY-NC-SA 4.0，版权归各作者。\n按现状提供、无任何担保；需要 Root，改动系统配置的风险自担。\n本应用禁止商用；一切要钱卖软件的都是骗子。", "Code is MIT licensed; artwork is CC BY-NC-SA 4.0 by its authors.\nProvided as-is with no warranty; requires root and you take the risk.\nNo commercial use; anyone charging money for this software is a scammer.");
        EN.put("打不开链接", "Cannot open link");
        EN.put("大肥鱼", "Dafeiyu");
        EN.put("和大肥鱼说话", "Talk to Dafeiyu");
        EN.put("日志", "Logs");
        EN.put("打开运行日志", "Open runtime logs");
        EN.put("检查更新", "Check for updates");
        EN.put("检查新版本", "Check for a new version");
        EN.put("在浏览器查看完整更新日志", "View full changelog in browser");
        EN.put("复制链接", "Copy link");
        EN.put("链接已复制，可粘贴到浏览器或发给电脑打开", "Link copied. Paste it in a browser or send it to your computer.");
        EN.put("点附件直接在应用内下载（APK 与源码）；若浏览器打开发布页要求登录 GitHub，请改用应用内下载或复制链接。旧签名用户请选 oldkey 包。", "Tap an attachment to download in the app (APK and source). If the browser asks you to sign in to GitHub on the release page, use in-app download or copy the link instead. Old-signature users should choose the oldkey APK.");
        EN.put("AI 接口余额不足：请到模型平台充值，或在管家「设置」里换一个 Key / 接口。", "The AI endpoint reports insufficient balance. Top up on the model platform, or switch Key / endpoint in butler Settings.");
        EN.put("API Key 无效或已过期：请到管家「设置」重新填写。", "The API Key is invalid or expired. Enter it again in butler Settings.");
        EN.put("请求太频繁了，稍等一会儿再试。", "Too many requests. Wait a moment and try again.");
        EN.put("连不上模型接口：检查网络或接口地址后再试。", "Cannot reach the model endpoint. Check the network or endpoint URL and try again.");
        EN.put("出了点问题：", "Something went wrong: ");
        EN.put("来了。网络的事问吧。", "Here. Ask me about the network.");
        EN.put("在。今天网络还好吧？", "I'm here. Network doing okay today?");
        EN.put("鲸鱼管家在岗。有事说。", "Whale butler on duty. What is it?");
        EN.put("……又在刷手机？有话就说。", "...on your phone again? Just say it.");
        EN.put("嗯。我在。", "Mm. I'm here.");
        EN.put("最新版本", "Latest version");
        EN.put("发现新版本", "New version found");
        EN.put("软件 v — · 后台组件 — · 内核 —", "Software v — · Backend — · Kernel —");
        EN.put("APK 更新包", "APK update");
        EN.put("源码 / 附件", "Source / attachment");
        EN.put("下载地址为空", "Empty download URL");
        EN.put("当前版本 v", "Current version v");
        EN.put("最新 ", "latest ");
        EN.put("会清掉节点降温记录，继续吗？", "This clears node cooldown history. Continue?");
        EN.put("会移除所有已设定的定时动作，继续吗？", "This removes all scheduled actions. Continue?");
        EN.put("改动会先备份 .bak 再重启 NetProxy", "Changes are backed up to .bak before restarting NetProxy");
        EN.put("本应用禁止商用；一切要钱卖软件的都是骗子。", "No commercial use; anyone charging money for this software is a scammer.");
        EN.put("剩余流量|距离下次重置|套餐到期|官网", "Remaining data|next reset|plan expiry|official site");
        EN.put("‹ 返回", "‹ Back");
        EN.put("会用 .bak 覆盖当前的 netproxy.json 和 sing-box 配置并重启 NetProxy。确认吗？",
                "This replaces the current netproxy.json and sing-box config with .bak and restarts NetProxy. Continue?");
        EN.put("一键回滚", "One-tap rollback");
        EN.put("会从 game-list.txt 读取包名并覆盖当前列表。继续吗？",
                "This reads package names from game-list.txt and replaces the current list. Continue?");
        EN.put("还没有缓存", "No cache yet");
        EN.put("暂无缓存（状态刷新成功后自动记录）", "No cache yet (recorded after a successful status refresh)");
        EN.put("从 GitHub Releases 取最新版本号（点击填仓库）", "Check the latest version on GitHub Releases (tap to set repo)");
        EN.put("填 GitHub 仓库 owner/repo，从 Releases 取最新版本号", "Enter the GitHub repo owner/repo to read the latest release");
        EN.put("enabled=1 开启；动作 proxy_on / proxy_off / game_on / game_off / 留空",
                "enabled=1 to turn on; action: proxy_on / proxy_off / game_on / game_off / empty");
        EN.put("包名，如 com.example.app", "Package, e.g. com.example.app");
        EN.put("保存规则", "Saving rules");
        EN.put("先填包名", "Enter a package name first");
        EN.put("还没有测速记录", "No speed test history yet");
        EN.put("读不到测速记录", "Cannot read speed history");
        EN.put("文件里没有合法包名", "No valid package name in the file");
        EN.put("没有可回滚的备份（.bak）", "No .bak backup to roll back to");
        EN.put("读不到当前配置", "Cannot read current config");
        EN.put("没有 .bak 备份，无法对比", "No .bak backup to diff against");
        EN.put("与备份一致，没有差异", "Identical to the backup, no differences");
        EN.put("还没填更新仓库（设置里填 owner/repo）", "No update repo set (enter owner/repo in settings)");
        EN.put("读不到 sing-box 配置", "Cannot read sing-box config");
        EN.put("配置里没有 route 段", "No route section in config");
        EN.put("没有变化", "No change");
        EN.put("写入失败", "Write failed");
        EN.put("导出失败：", "Export failed: ");
        EN.put("导入失败：", "Import failed: ");
        EN.put("回滚失败：", "Rollback failed: ");
        EN.put("对比失败：", "Diff failed: ");
        EN.put("检查失败：", "Check failed: ");
        EN.put("修改失败：", "Edit failed: ");
        EN.put("重启失败：", "Restart failed: ");
        EN.put("执行失败：", "Run failed: ");
        EN.put("守护进程没在跑，已尝试自动拉起并提醒。", "The guard daemon is not running; tried to restart it and notified.");
        EN.put("守护提醒", "Guard alerts");
        EN.put("记住了", "Noted");
        EN.put("定时格式不对，要 HH:MM 动作", "Bad schedule format, expected HH:MM action");
        EN.put("鲸鱼代理运行日志", "FeiyuNetProxy logs");
        EN.put("失败", "Failed");
        EN.put("超时", "Timeout");
        EN.put("异常", "Errors");
        EN.put("还没配置 API Key，点右上角「设置」", "API Key not set; tap Settings at top right");
        EN.put("API 没有返回内容", "API returned nothing");
        EN.put("（空）", "(empty)");
        EN.put("（无）", "(none)");
        EN.put("社区二创形象，非 DeepSeek 官方。\n\n原型设计：上善无形 / 上善\nDeepSeek 拟人化二次设计：ZipZipPipe\n衍生制作与整理：bloodarea\n\n许可：CC BY-NC-SA 4.0（署名—非商业性使用—相同方式共享）\n图片：女仆鲸鱼娘立绘（萌娘百科 DeepSeek娘条目）\n图集：github.com/Iphsiibl/deepseek-whale-girl-gallery\n\n本应用禁止商用；一切要钱卖软件的都是骗子。",
                "Community fan art, not official DeepSeek.\n\nOriginal concept: 上善无形 / 上善\nAnthropomorphic redesign: ZipZipPipe\nDerivative production: bloodarea\n\nLicense: CC BY-NC-SA 4.0\nImage: maid whale girl illustration\nGallery: github.com/Iphsiibl/deepseek-whale-girl-gallery\n\nThis app is not for commercial use; anyone who charges money for this software is a scammer.");
        EN.put("保存并启用", "Save & enable");
        EN.put("保存并停用", "Save & disable");
        EN.put("保存并检查", "Save & check");
        EN.put("加入直连", "Add to direct");
        EN.put("移出直连", "Remove from direct");
        EN.put("条件自动切换规则", "Condition rules");
        EN.put("规则已保存并启用；守护每 30 秒检查一次", "Rules saved and enabled; the daemon checks every 30 s");
        EN.put("规则已保存并停用", "Rules saved and disabled");
        EN.put("VPN 通道检查", "VPN channel check");
        EN.put("改前自动留档，可按 ID 还原并重启 NetProxy", "Snapshots before edits; restore by ID and restart NetProxy");
        EN.put("返回", "Back");
        EN.put("局域网控制台已关闭", "LAN console stopped");
        EN.put("会立刻 kill 掉 NetProxy 核心，网络会断几十秒，等守护自动拉起。确认吗？", "This kills the NetProxy core immediately; the network will drop for tens of seconds while the guard revives it. Continue?");
        EN.put("粘贴 FY1. 开头的分享码", "Paste a share code starting with FY1.");
        EN.put("体检式只读检查；真实注入会 kill 核心进程，等守护自愈（最多 55 秒），期间网络会断。", "Health check is read-only; live injection kills the core and waits for the guard (up to 55 s), during which the network drops.");
        EN.put("导入分享码", "Import share code");
        EN.put("只在同一局域网下能访问，关闭应用后服务会停。", "Reachable only on the same LAN; stops when the app closes.");
        EN.put("后台脚本 v", "Script v");
        EN.put("覆盖当前配置并重启 NetProxy，继续吗？", "Overwrite the current config and restart NetProxy. Continue?");
        EN.put("导出：把规则、定时、AI 记忆、游戏列表打成带校验的短码，发给朋友即可导入。\\n导入：粘贴对方发来的 FY1. 开头的码。\\n", "Export: pack rules, schedules, AI memory and game list into a checksummed code to share.\\nImport: paste a code starting with FY1.\\n");
        EN.put("鲸鱼代理 · FeiyuNetProxy", "FeiyuNetProxy");
        EN.put("还原快照", "Restore snapshot");
        EN.put("会用快照 ", "Uses snapshot ");
        EN.put("真实故障注入", "Live fault injection");
        EN.put("已开启：", "On: ");
        EN.put("已复制到剪贴板", "Copied to clipboard");
        EN.put("还没有", "none yet");
        EN.put("记录于 ", "Recorded at ");
        EN.put("确认添加", "Confirm add");
        EN.put("中文", "Chinese");
        EN.put("已存在", "EXISTS");
        EN.put("未找到", "NOT FOUND");
        EN.put("已删除", "REMOVED");
        EN.put(" 个包名", " packages");
        EN.put("打开 FeiyuNetProxy：更多功能 → 检查更新，查看更新说明并可下载", "Open FeiyuNetProxy: More → Check updates to read the notes and download");
        EN.put("（GitHub API 限流，稍后再试或打开发布页）", "(GitHub API rate-limited; try later or open the releases page)");
        EN.put("…差异过多，只列前 30 处", "…too many differences; showing first 30");
        EN.put("），去点一次「安装 / 更新后台组件」", "), tap Install / update components once");
        EN.put(" 条", " entries");
        EN.put("Auto 已补空闲回收；", "Auto idle timeout set; ");
        EN.put("auto_start 字段缺失且写入失败；", "auto_start missing and write failed; ");
        EN.put("auto_start 已开启；", "auto_start enabled; ");
        EN.put("Auto 已补伪节点排除；", "Auto fake-node exclusion added; ");
        EN.put("事务快照 ", "Snapshot ");
        EN.put("netproxy.json 解析失败；", "netproxy.json parse failed; ");
        EN.put("Auto 已补测速间隔；", "Auto test interval set; ");
        EN.put("auto_start 已补开；", "auto_start turned on; ");
        EN.put("netproxy.json 不可读；", "netproxy.json unreadable; ");
        EN.put("（耗时 ", "(took ");
        EN.put("auto_start 写入失败；", "auto_start write failed; ");
        EN.put("Auto 已补容差；", "Auto tolerance set; ");
        EN.put("auto_start 已开；", "auto_start on; ");
        EN.put("内核有新版 ", "Kernel update: ");
        EN.put("设置已导出到 ", "Settings exported to ");
        EN.put("已用 .bak 还原：", "Restored from .bak: ");
        EN.put("确认添加（", "Add selected (");
        EN.put("已加入直连：", "Added to direct: ");
        EN.put("已移出直连：", "Removed from direct: ");
        EN.put("没找到 ", "Not found: ");
        EN.put("已设定时 ", "Scheduled ");
        EN.put("当前直连：", "Current direct: ");
        EN.put("最新版本 ", "Latest ");
        EN.put("已导出 ", "Exported ");
        EN.put("已导入 ", "Imported ");
        EN.put("已导出到 ", "Exported to ");
        EN.put("还开着", "still on");
        EN.put("点「采纳建议」会把 Speed 切到上面推荐节点。", "Adopting the suggestion switches Speed to the recommended node.");
        EN.put("支持键：", "Supported keys:");
        EN.put("wifi / cell：网络类型动作", "wifi / cell: network-type action");
        EN.put("night_start / night_end / night：夜间时段", "night_start / night_end / night: night window");
        EN.put("lowbatt / lowbatt_action：电量阈值", "lowbatt / lowbatt_action: battery threshold");
        EN.put("wifi_ssid / wifi_ssid_action：连上某 WiFi", "wifi_ssid / wifi_ssid_action: on a specific Wi-Fi");
        EN.put("app / app_action：打开某应用", "app / app_action: on a specific app");
        EN.put("dnsfail / dnsfail_action：DNS 失败次数达到阈值", "dnsfail / dnsfail_action: DNS failure count reaches threshold");
        EN.put("dryrun=1：只记日志不动手", "dryrun=1: log only, do not act");
        EN.put("导出：把规则、定时、AI 记忆、游戏列表打成带校验的短码，发给朋友即可导入。", "Export: pack rules, schedules, AI memory and game list into a checksummed code to share.");
        EN.put("导入：粘贴对方发来的 FY1. 开头的码。", "Import: paste a code starting with FY1.");
        EN.put("发现：", "Findings: ");
        EN.put("建议一步：", "Next step: ");
        EN.put("放大", "Expand");
        EN.put("执行结果", "Result");
        EN.put("（", "(");
        EN.put("想说什么…", "Say something…");
        EN.put("搜索日志…", "Search logs…");
        EN.put("点「采纳建议」会把 Speed 切到上面推荐节点。", "Adopting the suggestion switches Speed to the recommended node.");
        EN.put("在电脑浏览器打开这个地址就能看状态、开关代理；token 每次启动都会变。", "Open this address in a PC browser to view status and toggle the proxy; the token changes on every start.");
        EN.put("日本", "JP");
        EN.put("在跑", "running");
        EN.put("韩国", "KR");
        EN.put("套餐", "plan");
        EN.put("东京", "Tokyo");
        EN.put("未在跑", "not running");
        EN.put("其他", "Other");
        EN.put("香港", "Hong Kong");
        EN.put("缺失", "missing");
        EN.put("读不到", "unavailable");
        EN.put("台湾", "Taiwan");
        EN.put("新加坡", "Singapore");
        EN.put("流量", "traffic");
        EN.put("到期", "expired");
        EN.put("美国", "US");
        EN.put("官网", "official");
        EN.put("剩余", "remaining");
        EN.put(" 个；", " present; ");
        EN.put(" 个\\n", " present\\n");
        EN.put(" 个；伪节点 ", " present; fake nodes ");
        EN.put("   手动重启也失败：", "   Manual restart also failed: ");
        EN.put("   已手动重启，请刷新状态确认", "   Manually restarted; refresh to confirm");
        EN.put("代理控制", "Proxy control");
        EN.put("脚本 v", "Script v");
        EN.put(" 旧: ", " old: ");
        EN.put(" 新: ", " new: ");
        EN.put("出口 / Auto / Speed", "Exit / Auto / Speed");
        EN.put(" · 游戏模式 ", " · Game mode ");
        EN.put("失败 ", "Failed ");
        EN.put("暂停 / 游戏模式", "Paused / Game mode");
        EN.put("服务", "Service");
        EN.put("暂停 ", "Paused ");
        EN.put("就绪", "Ready");
        EN.put("鲸鱼代理 · 局域网控制台", "FeiyuNetProxy · LAN console");
        EN.put(" 个", " items");
        EN.put(" 覆盖当前配置并重启 NetProxy，继续吗？", " Overwrite the current config and restart NetProxy. Continue?");
        EN.put("角色卡", "Character card");
        EN.put("跟随模型", "Follow model");
        EN.put("自动选路", "Auto route");
        EN.put("管家", "Butler");
        EN.put("大肥鱼（鲸鱼娘）", "Dafeiyu (Whale girl)");
        EN.put("白龙娘", "White Dragon");
        EN.put("白龙娘（GPT）", "White Dragon (GPT)");
        EN.put("克劳德娘", "Claude-chan");
        EN.put("克劳德娘（Claude）", "Claude-chan (Claude)");
        EN.put("双子星娘", "Gemini twins");
        EN.put("双子星娘（Gemini）", "Gemini twins (Gemini)");
        EN.put("清言娘", "Qingyan");
        EN.put("清言娘（GLM）", "Qingyan (GLM)");
        EN.put("月之暗面娘", "Moonshot");
        EN.put("月之暗面娘（Kimi）", "Moonshot (Kimi)");
        EN.put("海螺少女", "Conch girl");
        EN.put("海螺少女（MiniMax）", "Conch girl (MiniMax)");
        EN.put("阶跃娘", "Stepfun");
        EN.put("阶跃娘（StepFun）", "Stepfun (StepFun)");
        EN.put("千问大小姐", "Qwen lady");
        EN.put("千问大小姐（Qwen）", "Qwen lady (Qwen)");
        EN.put("小G娘", "Little G");
        EN.put("小G娘（Grok）", "Little G (Grok)");
        EN.put("哈基米", "Hakimi");
        EN.put("哈基米（Gemini）", "Hakimi (Gemini)");
        EN.put("克大小姐", "Claude-sama");
        EN.put("克大小姐（Claude）", "Claude-sama (Claude)");
        EN.put("DNS 泄漏测试：DoH 对照失败（网络不通或接口被拦）\\n", "DNS leak test: DoH cross-check failed (network down or blocked)\\n");
        EN.put("结果一致（未见改写）", "result matches (no rewriting seen)");
        EN.put("出口 IPv4：", "Exit IPv4: ");
        EN.put("NetProxy 就绪但系统未见 VPN 接管", "NetProxy is ready but no VPN transport is active");
        EN.put("隐私泄漏体检 · 未见明显异常\\n", "Privacy leak check · no obvious anomaly\\n");
        EN.put("未见 VPN 接管", "no VPN transport");
        EN.put("DNS 结果与 DoH 不一致", "DNS result differs from DoH");
        EN.put("马来西亚", "Malaysia");
        EN.put("结果不一致（可能被本地 DNS 改写或分流）", "result differs (local DNS rewrite or split routing?)");
        EN.put("（与出口 ", " (vs exit ");
        EN.put("法国", "France");
        EN.put("需注意：", "Attention: ");
        EN.put("建议：IPv6 可达时确认 NetProxy 的 IPv6 组与路由接管生效；DNS 异常先查分流/DoH 配置；出口与节点地区不一致时检查规则组。", "Hints: if IPv6 is reachable, confirm the IPv6 group and routing are active in NetProxy; for DNS anomalies check split/DoH config; if the exit region differs from the node region, check the rule groups.");
        EN.put("VPN 接管中", "VPN captured");
        EN.put("加拿大", "Canada");
        EN.put("节点地区：", "Node region: ");
        EN.put(" · 系统 DNS ", " · system DNS ");
        EN.put(" 项需注意\\n", " issue(s) to check\\n");
        EN.put("德国", "Germany");
        EN.put("出口国家与节点地区不一致", "exit country differs from node region");
        EN.put("英国", "UK");
        EN.put("出口国家/地区：", "Exit country/region: ");
        EN.put("澳大利亚", "Australia");
        EN.put("IPv6：不可达（未见直连泄漏）\\n", "IPv6: unreachable (no direct leak seen)\\n");
        EN.put("系统 DNS 解析失败", "system DNS resolution failed");
        EN.put("（与出口一致）\\n", " (matches exit)\\n");
        EN.put("DNS：系统解析失败，DoH 正常\\n", "DNS: system resolution failed, DoH normal\\n");
        EN.put("荷兰", "Netherlands");
        EN.put("DNS：系统解析与 DoH ", "DNS: system resolution vs DoH ");
        EN.put(" 不一致，可能走了别的出口）\\n", " differs, possibly another exit)\\n");
        EN.put("系统网络：", "System network: ");
        EN.put("隐私泄漏体检 · 发现 ", "Privacy leak check · found ");
        EN.put("DNS 泄漏测试：DoH 对照失败（网络不通或接口被拦）\n", "DNS leak test: DoH cross-check failed (network down or blocked)\n");
        EN.put("IPv6：不可达（未见直连泄漏）\n", "IPv6: unreachable (no direct leak seen)\n");
        EN.put("DNS：系统解析失败，DoH 正常\n", "DNS: system resolution failed, DoH normal\n");
        EN.put("模型返回为空（可能只给了思考内容），请重试或换模型", "Model returned no content (maybe only reasoning). Retry or switch models.");
        EN.put("图", "Img");
        EN.put("图✓", "Img✓");
        EN.put("没有可用的图片选择器", "No image picker available");
        EN.put("图片读取失败", "Failed to read image");
        EN.put("图片已附加，发消息时一起带上", "Image attached; it will be sent with your message");
        EN.put("主机名不合法", "Invalid hostname");
        EN.put("ping 无输出（可能被限制或没有 ping 命令）", "ping returned nothing (restricted or no ping binary)");
        EN.put("域名不合法", "Invalid domain");
        EN.put("DNS 对照 · ", "DNS compare · ");
        EN.put("系统解析：", "System resolution: ");
        EN.put("无结果", "no result");
        EN.put("系统解析：失败（", "System resolution: failed (");
        EN.put("DoH：失败或无 A 记录", "DoH: failed or no A record");
        EN.put("DoH：", "DoH: ");
        EN.put("URL 为空", "URL is empty");
        EN.put("HTTP 探测失败：", "HTTP probe failed: ");
        EN.put("专家网络诊断", "Expert network diagnosis");
        EN.put("条件规则为空", "Conditional rules are empty");
        EN.put("，当前 ", "（current ");
        EN.put("（GitHub API 限流，稍后再试）", " (GitHub API rate limited, try later)");
        EN.put("代理内核有更新", "Proxy kernel update available");
        EN.put("（当前 ", " (current ");
        EN.put("已有 ", "Available: ");
        EN.put("检查失败：更新日志里没找到内核版本", "Check failed: kernel version not found in changelog");
        EN.put("当前内核比 NetProxy 最新版还新（", "Current kernel is newer than the latest NetProxy (");
        EN.put("内核已是最新（NetProxy ", "Kernel is up to date (NetProxy ");
        EN.put("一键更新内核", "One-tap kernel update");
        EN.put("将下载最新 NetProxy 模块（含内核）并覆盖安装，装完需要重启手机。继续？", "Downloads the latest NetProxy module (with kernel) and installs it over the current one. A reboot is needed. Continue?");
        EN.put("更新", "Update");
        EN.put("正在下载并安装最新 NetProxy 模块…", "Downloading and installing the latest NetProxy module…");
        EN.put("，但没找到 Magisk 或 KernelSU，请手动在管理器里安装", ", but Magisk/KernelSU was not found; install it manually in the manager");
        EN.put(" 重启生效后可再检查内核版本。", " Re-check the kernel version after reboot.");
        EN.put(" 字节）", " bytes)");
        EN.put("更新失败：模块包不完整（", "Update failed: incomplete module zip (");
        EN.put(" 的模块包", " module package");
        EN.put("模块已下载到 ", "Module downloaded to ");
        EN.put("更新失败：下载 HTTP ", "Update failed: download HTTP ");
        EN.put("更新失败：没找到 NetProxy ", "Update failed: no download for NetProxy ");
        EN.put(" 已安装（", " installed (");
        EN.put("更新失败：查不到 NetProxy 最新版本", "Update failed: cannot find the latest NetProxy version");
        EN.put("更新失败：", "Update failed: ");
        EN.put("网络信息\\n", "Network info\\n");
        EN.put("当前链路：", "Active link: ");
        EN.put("WiFi ", "WiFi ");
        EN.put("蜂窝 ", "cellular ");
        EN.put("以太网 ", "Ethernet ");
        EN.put("系统 DNS：", "System DNS: ");
        EN.put("网络域：", "Network domains: ");
        EN.put("MTU：", "MTU: ");
        EN.put("读取网络信息失败\\n", "Failed to read network info\\n");
        EN.put(" · 暂停=", " · paused=");
        EN.put(" · 出口=", " · exit=");
        EN.put("FeiyuNetProxy ", "FeiyuNetProxy ");
        EN.put(" · 诊断包\\n", " · diagnostics\\n");
        EN.put("时间：", "Time: ");
        EN.put("内核：", "Kernel: ");
        EN.put("===== 诊断 =====", "===== Diagnose =====");
        EN.put("===== 隐私 =====", "===== Privacy =====");
        EN.put("===== VPN =====", "===== VPN =====");
        EN.put("===== 延迟 =====", "===== Delays =====");
        EN.put("===== 日志尾部 =====", "===== Log tail =====");
        EN.put("诊断包已导出：", "Diagnostics exported: ");
        EN.put("帮我做一次专家网络体检", "Run an expert network check");
        EN.put("专家体检", "Expert check");
        EN.put("读取网络信息失败\n", "Failed to read network info\n");
        EN.put(" · 诊断包\n", " · diagnostics\n");
        EN.put("网络信息\n", "Network info\n");
        EN.put("革新实验", "New features");
        EN.put("网络副驾", "Network copilot");
        EN.put("看样本提建议，确认后才换节点", "Suggests from samples; switches only after you confirm");
        EN.put("体验评分与周报", "Experience score & weekly report");
        EN.put("按成功率和耗时给节点打分", "Scores nodes by success rate and latency");
        EN.put("事件自动化", "Event automation");
        EN.put("按 WiFi、应用、DNS 失败等事件触发，带干跑", "Triggers on Wi-Fi, app, DNS failures; supports dry-run");
        EN.put("网络诊断", "Network diagnosis");
        EN.put("查状态、日志、配置，给一步修复建议", "Checks state, logs and config, suggests a one-step fix");
        EN.put("局域网网页控制台", "LAN web console");
        EN.put("电脑浏览器凭 token 看状态、切代理", "Control from a PC browser with a token");
        EN.put("配置分享码", "Config share code");
        EN.put("把规则、定时、AI 记忆打包成带校验的短码", "Packs rules, schedules and AI memory into a checksummed code");
        EN.put("配置事务快照", "Config snapshots");
        EN.put("改前自动留档，可按时间线还原", "Auto-archived before changes; restore by ID");
        EN.put("网络消防演习", "Network fire drill");
        EN.put("体检式演练：API、探测、守护、脚本、配置", "Health-check drill: API, probe, guard, scripts, config");
        EN.put("隐私泄漏体检", "Privacy leak check");
        EN.put("出口 IP、IPv6、DNS 对照", "Exit IP, IPv6 and DNS cross-check");
        EN.put("VPN 通道冲突", "VPN channel conflict");
        EN.put("检测其他 VPN/加速器是否抢占通道", "Detects another VPN/accelerator taking the VPN slot");
        EN.put("节点画像", "Node profile");
        EN.put("按地区挑最快，标出到期/流量伪节点", "Fastest per region; flags expired/traffic fake nodes");
        EN.put("连接看板", "Connections board");
        EN.put("当前活动连接与流量排行", "Active connections and top traffic");
        EN.put("WebDAV 同步", "WebDAV sync");
        EN.put("上传/下载规则、定时、AI 记忆、游戏列表", "Upload/download rules, schedules, AI memory, game list");
        EN.put("采纳建议", "Adopt suggestion");
        EN.put("看体验评分", "View scores");
        EN.put("测一次", "Probe now");
        EN.put("编辑规则", "Edit rules");
        EN.put("复制地址", "Copy URL");
        EN.put("关闭服务", "Stop server");
        EN.put("导出", "Export");
        EN.put("导入", "Import");
        EN.put("还原", "Restore");
        EN.put("还原最近", "Restore latest");
        EN.put("上传", "Upload");
        EN.put("下载", "Download");
        EN.put("体检式", "Health check");
        EN.put("真实注入", "Live fault injection");
        EN.put("关闭", "Close");
        EN.put("还原配置快照", "Restore config snapshot");
        EN.put("先填快照 ID", "Enter a snapshot ID first");
        EN.put("快照 ID（如 20261227-183500）", "Snapshot ID (e.g. 20261227-183500)");
        EN.put("WebDAV 同步", "WebDAV sync");
        EN.put("凭据只存本机；上传/下载的是规则、定时、AI 记忆、游戏列表。", "Credentials stay on device; rules, schedules, AI memory and game list are synced.");
        EN.put("用户名（可空）", "User (optional)");
        EN.put("密码 / 应用专用密码", "Password / app password");
        EN.put("指挥台", "Command deck");
        EN.put("打字说一句，本地直接执行，不用 AI Key", "Type a command; runs locally without an AI key");
        EN.put("例如：开代理 / 切到香港 / 诊断", "e.g. proxy on / switch Hong Kong / diagnose");
        EN.put("执行", "Run");
        EN.put("自动驾驶", "Autopilot");
        EN.put("应用在后台时发现服务掉线会自动重启并拉起守护", "Restarts the service and guard when it is down");
        EN.put("自动驾驶已开启", "Autopilot on");
        EN.put("自动驾驶已关闭", "Autopilot off");
        EN.put("执行中…", "Running…");
        EN.put("更多功能", "More");
        EN.put("自动化 · 配置与备份 · 系统", "Automation · Config & backup · System");
        EN.put("条件自动切换 · 分应用直连 · 延迟历史 · 导入导出 · 回滚与对比 · 更新检查",
                "Condition rules · Per-app direct · Delay history · Import/export · Rollback & diff · Update check");
        EN.put("进入更多功能", "Open more features");
        EN.put("自动化", "Automation");
        EN.put("配置与备份", "Config & backup");
        EN.put("系统", "System");
        EN.put("条件自动切换", "Condition rules");
        EN.put("按 WiFi / 蜂窝、夜间时段、低电量自动切换代理或游戏模式",
                "Auto proxy/game switch by Wi-Fi/cellular, night window and low battery");
        EN.put("分应用直连", "Per-app direct");
        EN.put("把指定包名加入或移出直连规则", "Add or remove package names in the direct rule");
        EN.put("节点延迟历史", "Node delay history");
        EN.put("查看各节点最近测速；连续变慢的节点会被避开",
                "Recent latency per node; nodes that keep slowing are avoided");
        EN.put("一键回滚配置", "One-tap rollback");
        EN.put("用 .bak 覆盖当前 netproxy.json 与 sing-box 配置并重启",
                "Restore netproxy.json and sing-box config from .bak and restart");
        EN.put("配置对比 · netproxy.json", "Config diff · netproxy.json");
        EN.put("配置对比 · sing-box", "Config diff · sing-box");
        EN.put("与 .bak 逐行对比", "Line diff against .bak");
        EN.put("导出游戏列表", "Export game list");
        EN.put("写到 Download/FeiyuNetProxy/game-list.txt", "Write to Download/FeiyuNetProxy/game-list.txt");
        EN.put("导入游戏列表", "Import game list");
        EN.put("从 Download/FeiyuNetProxy/game-list.txt 读取并覆盖", "Read from Download/FeiyuNetProxy/game-list.txt and replace");
        EN.put("状态缓存", "State cache");
        EN.put("查看上次成功读取的服务状态与时间", "Last successful service state and time");
        EN.put("脚本版本 / AI 记忆", "Script version / AI memory");
        EN.put("查看 App 与后台脚本版本、AI 记住的偏好", "App and script version, saved AI preferences");
        EN.put("检查更新", "Check for updates");
        EN.put("从 GitHub Releases 取最新版本号", "Read the latest version from GitHub Releases");
        EN.put("‹ 返回", "‹ Back");
        EN.put("enabled=1 开启；动作 proxy_on / proxy_off / game_on / game_off / 留空",
                "enabled=1 to enable; actions: proxy_on / proxy_off / game_on / game_off / blank");
        EN.put("改动会先备份 .bak 再重启 NetProxy", "Changes are backed up to .bak and NetProxy restarts");
        EN.put("填 GitHub 仓库 owner/repo，从 Releases 取最新版本号",
                "Owner/repo on GitHub; latest version comes from Releases");
        EN.put("暂无缓存（状态刷新成功后自动记录）", "No cache yet (recorded after a successful refresh)");
        EN.put("从 GitHub Releases 取最新版本号（点击填仓库）", "Read latest version from GitHub Releases (tap to set repo)");
        EN.put("会用 .bak 覆盖当前的 netproxy.json 和 sing-box 配置并重启 NetProxy。确认吗？",
                "Overwrite netproxy.json and sing-box config with .bak and restart NetProxy. Continue?");
        EN.put("会从 game-list.txt 读取包名并覆盖当前列表。继续吗？",
                "Read package names from game-list.txt and replace the current list. Continue?");
        EN.put("先填包名", "Enter a package name first");
        EN.put("还没有缓存", "No cache yet");
        EN.put("（空）", "(empty)");
        EN.put("AI 记忆：", "AI memory: ");
        EN.put("包名，如 com.example.app", "Package, e.g. com.example.app");
        EN.put("没有变化", "No changes");
        EN.put("还没有测速记录", "No speed tests yet");
        EN.put("与备份一致，没有差异", "Identical to the backup, no diff");
        EN.put("没有 .bak 备份，无法对比", "No .bak backup to compare");
        EN.put("没有可回滚的备份（.bak）", "No .bak backup to roll back to");
        EN.put("还没填更新仓库（设置里填 owner/repo）", "No repo set (enter owner/repo)");
        EN.put("读不到测速记录", "Cannot read speed history");
        EN.put("读不到当前配置", "Cannot read current config");
        EN.put("读不到 sing-box 配置", "Cannot read sing-box config");
        EN.put("配置里没有 route 段", "No route section in the config");
        EN.put("文件里没有合法包名", "No valid package names in the file");
        EN.put("守护提醒", "Guard alert");
        EN.put("守护进程没在跑，已尝试自动拉起并提醒。", "Guard is not running; restarted it and raised this alert.");
    }

    private I18n() {}

    static String language(Context c) {
        String l = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "");
        if (!l.isEmpty()) return l;
        return Locale.getDefault().getLanguage().startsWith("zh") ? "zh" : "en";
    }

    static boolean isEnglish(Context c) {
        return "en".equals(language(c));
    }

    static void setLanguage(Context c, String lang) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lang).commit();
        applyLocale(c, lang);
    }

    static void applyLocale(Context c, String lang) {
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(c.getResources().getConfiguration());
        cfg.setLocale(locale);
        c.getResources().updateConfiguration(cfg, c.getResources().getDisplayMetrics());
    }

    static String t(Context c, String zh) {
        if (zh == null || !isEnglish(c)) return zh;
        String en = EN.get(zh);
        return en != null ? en : zh;
    }

    static String tr(Context c, String s) {
        if (s == null || s.isEmpty() || !isEnglish(c)) return s;
        String exact = EN.get(s);
        if (exact != null) return exact;
        if (s.indexOf('\n') >= 0) {
            String[] lines = s.split("\n", -1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.length; i++) {
                if (i > 0) sb.append('\n');
                sb.append(tr(c, lines[i]));
            }
            return sb.toString();
        }
        if (s.startsWith("最后更新 ")) return "Updated " + s.substring(5);
        if (s.startsWith("本地控制 · 不上传数据 · 鲸鱼娘署名 · v")) return "Local control · No upload · Whale girl credit · v" + s.substring("本地控制 · 不上传数据 · 鲸鱼娘署名 · v".length());
        if (s.matches("^[0-9]+ 个$")) {
            int n = Integer.parseInt(s.substring(0, s.length() - 2));
            return n + (n == 1 ? " item" : " items");
        }
        if (s.matches("^[0-9]+ 条$")) {
            int n = Integer.parseInt(s.substring(0, s.length() - 2));
            return n + (n == 1 ? " item" : " items");
        }
        if (s.startsWith("显示 ") && s.endsWith(" 条")) return "Showing " + s.substring(3, s.length() - 2);
        if (s.startsWith("已执行：")) return "Done: " + tr(c, s.substring(4));
        if (s.startsWith("开始下载：")) return "Starting download: " + s.substring(5);
        if (s.startsWith("下载失败：")) return "Download failed: " + s.substring(5);
        if (s.startsWith("已应用最优配置：")) return "Applied optimal setup: " + s.substring(8);
        if (s.startsWith("一键最优配置：")) return "One-tap setup: " + s.substring(7);
        if (s.startsWith("一键自修复：")) return "Self-repair: " + s.substring(6);
        if (s.startsWith("配置修复：")) return "Config repair: " + s.substring(5);
        if (s.startsWith("全面优化：")) return "Full optimize: " + s.substring(5);
        if (s.startsWith("已切 Proxy=Auto；")) return "Switched Proxy=Auto; " + s.substring(11);
        if (s.startsWith("自修复失败：")) return "Repair failed: " + tr(c, s.substring(6));
        if (s.startsWith("操作失败：")) return "Failed: " + tr(c, s.substring(5));
        if (s.startsWith("出了点问题：")) return "Problem: " + tr(c, s.substring(6));
        if (s.startsWith("复制失败：")) return "Copy failed: " + tr(c, s.substring(5));
        if (s.startsWith("安装完成")) return "Install complete" + s.substring(4);
        if (s.endsWith(" · 已配置")) return s.substring(0, s.length() - 5) + " · configured";
        if (s.startsWith("当前直连：")) return "Current direct: " + tr(c, s.substring(5));
        if (s.startsWith("记录于 ")) return "Recorded " + s.substring(4);
        if (s.startsWith("后台脚本 v")) return "Script v" + s.substring(6);
        if (s.startsWith("仓库 ")) return "Repo " + s.substring(3);
        if (s.startsWith("上次 ") && s.contains("：")) return "Last " + s.substring(3);
        if (s.startsWith("失败：")) return "Failed: " + tr(c, s.substring(3));
        if (s.startsWith("已加入直连：")) return "Added to direct: " + s.substring(6);
        if (s.startsWith("已移出直连：")) return "Removed from direct: " + s.substring(6);
        if (s.startsWith("已导出 ")) return "Exported " + s.substring(4);
        if (s.startsWith("已导入 ")) return "Imported " + s.substring(4);
        if (s.startsWith("最新版本 ")) return "Latest " + s.substring(5);
        if (s.startsWith("检查失败：")) return "Check failed: " + s.substring(5);
        if (s.startsWith("对比失败：")) return "Diff failed: " + s.substring(5);
        if (s.startsWith("导入失败：")) return "Import failed: " + s.substring(5);
        if (s.startsWith("导出失败：")) return "Export failed: " + s.substring(5);
        if (s.startsWith("回滚失败：")) return "Rollback failed: " + s.substring(5);
        if (s.startsWith("修改失败：")) return "Edit failed: " + s.substring(5);
        if (s.startsWith("重启失败：")) return "Restart failed: " + s.substring(5);
        if (s.startsWith("已还原快照 ")) return "Restored snapshot " + s.substring(6);
        if (s.startsWith("已上传到 WebDAV")) return "Uploaded to WebDAV";
        if (s.startsWith("上传失败：")) return "Upload failed: " + s.substring(5);
        if (s.startsWith("下载失败：")) return "Download failed: " + s.substring(5);
        if (s.startsWith("已从 WebDAV 拉取并导入")) return "Fetched from WebDAV and imported";
        if (s.startsWith("已应用最优配置")) return "Optimisation applied: " + s.substring(7);
        if (s.equals("已关闭")) return "Off";
        if (s.equals("已开启")) return "On";
        if (s.startsWith("上次 ")) return "Last " + tr(c, s.substring(3));
        if (s.startsWith("记录于 ")) return "Recorded at " + s.substring(4);
        if (s.startsWith("后台脚本 v")) return "Script v" + s.substring(6);
        if (s.startsWith("仓库 ")) return "Repo " + s.substring(3);
        if (s.startsWith("AI 记忆：")) return "AI memory: " + s.substring(7);
        if (s.startsWith("未知（点安装/更新后台组件）")) return "Unknown (tap Install / update components)";
        if (s.startsWith("当前直连：")) return "Current direct: " + tr(c, s.substring(5));
        if (s.startsWith("最新版本 ")) return "Latest " + s.substring(5);
        if (s.startsWith("已导出 ")) return "Exported " + s.substring(4);
        if (s.startsWith("已导入 ")) return "Imported " + s.substring(4);
        if (s.startsWith("已加入直连：")) return "Added to direct: " + s.substring(7);
        if (s.startsWith("已移出直连：")) return "Removed from direct: " + s.substring(7);
        if (s.startsWith("没找到 ")) return "Not found: " + s.substring(4);
        if (s.startsWith("已设定时 ")) return "Scheduled " + s.substring(6);
        if (s.startsWith("内核有新版 ")) return "Kernel update: " + s.substring(6);
        if (s.startsWith("后台组件有新版本 v")) return "Backend scripts update: v" + s.substring(10);
        if (s.startsWith("内核已是最新（")) return "Kernel up to date (" + s.substring(8);
        if (s.startsWith("当前内核比最新发布还新（")) return "Current kernel is newer than the latest release (" + s.substring(13);
        if (s.startsWith("服务=")) return "Service=" + s.substring(3);
        if (s.startsWith("出口节点=")) return "Exit node=" + s.substring(5);
        if (s.startsWith("导出节点=")) return "Exit node=" + s.substring(5);
        if (s.startsWith("游戏模式=")) return "Game mode=" + s.substring(5);
        if (s.startsWith("自动游戏=")) return "Auto game=" + s.substring(5);
        if (s.startsWith("暂停=")) return "Paused=" + s.substring(3);
        if (s.startsWith("自修复=")) return "Self-repair=" + s.substring(4);
        if (s.startsWith("配置修复：")) return "Config repair: " + s.substring(5);
        if (s.startsWith("全面优化：")) return "Full optimization: " + s.substring(5);
        if (s.startsWith("一键自修复：")) return "Self-repair: " + s.substring(6);
        if (s.startsWith("一键最优配置：")) return "Optimal setup: " + s.substring(7);
        if (s.startsWith("Proxy 已切到 ")) return "Proxy switched to " + s.substring(8);
        if (s.startsWith("Speed 已切到 ")) return "Speed switched to " + s.substring(8);
        if (s.startsWith("已应用最优配置：")) return "Applied optimal setup: " + s.substring(8);
        if (s.startsWith("设置已导出到 ")) return "Settings exported to " + s.substring(7);
        if (s.startsWith("已写入并备份 .bak；")) return "Written and backed up to .bak; " + s.substring(10);
        if (s.startsWith("上次 ")) return "Last " + tr(c, s.substring(3));
        if (s.startsWith("后台脚本 v")) return "Script v" + s.substring(6);
        if (s.startsWith("仓库 ")) return "Repo " + s.substring(3);
        if (s.startsWith("当前直连：")) return "Current direct: " + tr(c, s.substring(5));
        if (s.startsWith("最新版本 ")) return "Latest " + s.substring(5);
        if (s.startsWith("已导出 ")) return "Exported " + s.substring(4);
        if (s.startsWith("已导入 ")) return "Imported " + s.substring(4);
        if (s.startsWith("已加入直连：")) return "Added to direct: " + s.substring(7);
        if (s.startsWith("已移出直连：")) return "Removed from direct: " + s.substring(7);
        if (s.startsWith("没找到 ")) return "Not found: " + s.substring(4);
        if (s.startsWith("失败：")) return "Failed: " + s.substring(3);
        if (s.startsWith("切换失败：")) return "Switch failed: " + s.substring(5);
        if (s.startsWith("确认添加（") && s.endsWith("）")) return "Add selected (" + s.substring(5, s.length() - 1) + ")";
        if (s.startsWith("已用 .bak 还原：")) return "Restored from .bak: " + s.substring(11);
        if (s.startsWith("失败：")) return "Failed: " + s.substring(3);
        if (s.startsWith("发现：")) return "Findings: " + tr(c, s.substring(3));
        if (s.startsWith("建议一步：")) return "Next step: " + tr(c, s.substring(5));
        if (s.startsWith("支持键：")) return "Supported keys:" + s.substring(4);
        if (s.startsWith("导出：")) return "Export: pack rules, schedules, AI memory and game list into a checksummed code to share.";
        if (s.startsWith("导入：粘贴")) return "Import: paste a code starting with FY1.";
        // 最后一步：按短语翻译报告类动态输出里剩下的中文
        if (s.matches(".*[\u4e00-\u9fff].*")) s = phrases(s);
        return s;
    }


    private static String phrases(String s) {
        if (s == null || s.isEmpty()) return s;
        String out = s;
        for (int i = 0; i < PHRASES.length; i++) {
            String k = PHRASES[i][0];
            if (out.contains(k)) out = out.replace(k, PHRASES[i][1]);
        }
        // 剩下的单字/短词
        out = out.replace("=否", "=no").replace("=是", "=yes").replace("=开", "=on").replace("=关", "=off")
                .replace("（", " (").replace("）", ")").replace(" 条", " entries")
                .replace("在跑", "running").replace("未在跑", "not running")
                .replace("配置：在", "Config: yes").replace("：在", ": yes")
                .replace("项", " items")
                .replace("缺失", "missing").replace("到期", "expired").replace("流量", "traffic")
                .replace("官网", "official").replace("剩余", "remaining").replace("套餐", "plan")
                .replace("香港", "HK").replace("日本", "JP").replace("东京", "Tokyo")
                .replace("新加坡", "SG").replace("台湾", "TW").replace("美国", "US")
                .replace("韩国", "KR").replace("其他", "Other")
                .replace(" 个", " ")
                .replace("：", ": ").replace("；", "; ")
                .replace("，", ", ").replace("。", ". ");
        return out;
    }

    static void localize(Context c, View root) {
        if (root == null) return;
        Object tag = root.getTag();
        if ("noi18n".equals(tag)) return;
        if (root instanceof EditText) {
            EditText et = (EditText) root;
            if (et.getHint() != null) et.setHint(tr(c, et.getHint().toString()));
            return;
        }
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            CharSequence cur = tv.getText();
            if (cur != null) {
                String next = tr(c, cur.toString());
                if (!next.equals(cur.toString())) tv.setText(next);
            }
            if (tv.getContentDescription() != null) {
                String next = tr(c, tv.getContentDescription().toString());
                if (!next.equals(tv.getContentDescription().toString())) tv.setContentDescription(next);
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) localize(c, g.getChildAt(i));
        }
    }

    static void localize(android.app.Activity a) {
        localize(a, a.getWindow().getDecorView());
    }

    static void localizeDialog(android.app.Activity a, android.app.Dialog d) {
        if (d != null && d.getWindow() != null) localize(a, d.getWindow().getDecorView());
    }
}
