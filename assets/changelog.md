# Changelog

## 8.6.0 — 网络信息、诊断包与专家体检快捷入口
- 新增 network_info 工具/动作：当前链路（WiFi/蜂窝/VPN/以太网）、系统 DNS、网络域、MTU、NetProxy 状态。
- 新增 export_diag 工具/动作：把应用版本、内核版本、网络信息、诊断、隐私体检、VPN 检查、延迟历史与三份日志尾部导出到 Download/FeiyuNetProxy/diagnosis-时间.txt。
- 聊天快捷指令加「专家体检」，一键让管家跑专家综合报告。

## 8.5.0 — 一键更新内核，修正内核更新误报
- 内核版本对话框新增「一键更新内核」：确认后下载最新 NetProxy 模块包（含 sing-box 内核）到 Download/FeiyuNetProxy，自动调用 Magisk（magisk --install-module）或 KernelSU（ksud module install）覆盖安装，装完提示重启；找不到管理器时提示手动安装。
- reF1nd 内核不再拿官方 SagerNet/sing-box 的 tag 对比（此前会把 1.15.0-beta.6-reF1nd.1 误报成落后 v1.15.0-beta.7）；改为读取 NetProxy 更新日志里的版本与内核，当前 9.2.5 内置 beta.6-reF1nd.1，已是最新。

## 8.4.1 — 修复流式回复满屏 null
- 流式 SSE 里 `content` 为 JSON null 时，optString 被转成字符串「null」并反复拼进回复；现在对 content、reasoning_content、tool_calls 的 id/name/arguments 都先判 isNull，非流式 content 同理。

## 8.4.0 — 专家级网络管家与多模态截图
- 新增专家网络工具：ping_host（丢包/延迟）、dns_lookup（系统解析 vs Cloudflare DoH）、http_probe（URL 状态码与耗时）、rules_show（条件规则）、expert_report（诊断+隐私体检+VPN 冲突综合报告）。
- 系统提示加入专家排查法：链路/丢包 → DNS → 代理/规则/节点 → 隐私与系统冲突，先给证据与结论，再做最小有效动作，修完复验。
- 聊天输入行加「图」按钮：从相册选图，压到 1024px 内 JPEG 85% 随消息以 image_url 发送给多模态模型；失败原因会提示；英文界面同步（Img / Img✓ 等）。
- 智能体动作链与原生 tools 同步加入 ping:host、dns:domain、http_probe:url、rules_show、expert_report。

## 8.3.0 — 管家流式输出
- 原生工具调用轮次改用 SSE 流式（stream=true），边生成边把输出显示在进度卡「· 写：…」一行，每 250ms 刷新一次。
- 流式聚合 content 与 tool_calls（按 index 拼 id/name/arguments），保持 6 轮智能体循环；接口若拒绝 tools 或流式失败仍回退旧 JSON 协议。

## 8.2.0 — 管家接入原生工具调用与修复后验证
- 管家请求支持 OpenAI 兼容的 `tools` 函数调用：模型可直接调用 net_status、net_diagnose、read_logs、node_delays、probe_nodes、score_nodes、node_profile、connections_board、privacy_check、vpn_check、network_drill、restart_service、self_repair、config_repair、optimize、rollback、clear_pause、proxy_on/off、game_on/off、list_nodes、set_speed、set_proxy、run_action、remember、schedule。
- 接口不支持 tools（返回 400/unsupported）时自动退回原来的 JSON 文本协议；返回原生 tool_calls 时按 tool_call_id 回传观察结果，继续下一轮。
- 上下文带最近 24 条（原 12 条）；提示词要求修复类动作后再读状态/诊断验证，没修好就换方案。

## 8.1.2 — 管家模型能力适配（面向强模型）
- 回复上限 2048→4096 tokens，读超时 90s→120s，智能体循环最多 5→6 轮；普通模型 temperature 0.4。
- 推理模型只给 reasoning_content、content 为空时不再把思考内容当回答，会明确报错让人重试或换模型；兼容任意 OpenAI 格式的模型名（gpt6.3a、cl5.6、df4.1f1214 之类都可直接填）。
- 8.1.1 加的模型名缩写识别只是给角色卡自动切换用的，跟“模型能力”无关。

## 8.1.1 — 识别缩写模型名（gpt6.3a / cl5.6 / df4.1f1214 等）
- 角色卡自动切换现在认得更多模型名写法：gpt 开头 → 白龙娘；cl 开头 / claude / sonnet / opus / haiku → 克大小姐；df、ds、deepseek、r1 → 大肥鱼；gem/gemini → 哈基米；qw/qwen/tongyi → 千问大小姐；glm/zhipu → 清言娘；kimi/moonshot → 月之暗面娘；mm/minimax/abab → 海螺少女；step → 阶跃娘；grok/xai → 小G娘。

## 8.1.0 — 管家模型适配与「……」修复
- 修复截图里反复只回「……」：模型输出不是 JSON 时以前会被吞掉，现在把正文当回答；JSON 前后带解释、带代码围栏也能解析。
- 默认模型改为 deepseek-reasoner（新装用户），普通模型 temperature 0.4、max_tokens 2048、超时 90s；推理模型不传 temperature，只回 reasoning_content 时也能接住。
- 空回复或纯标点会自动重试一次，仍空则给明确追问；提示词加规则：不许只回省略号、不装死、一次只问一个关键问题。
- 模型能力取决于你在管家设置里配置的接口与 Key；可接任意 OpenAI 兼容大模型（DeepSeek、GPT、Claude 兼容网关等）。

## 8.0.0 — 隐私泄漏体检完善
- 出口 IP 多源回退（ipify / ipwho.is / ipinfo / ip-api / ifconfig.me），同时给出城市、ISP，ipinfo 不通也能识别出口国家。
- 新增节点地区对照：出口国家与所选节点地区不一致时提示可能走了别的出口/分流。
- 展示系统网络是否处于 VPN 接管、系统 DNS 服务器；NetProxy ready 但系统没 VPN 时给出告警。
- IPv6 用 v6 专用接口测试，能取到地址时查归属国家并与 IPv4 出口对照，判断是正常接管还是直连泄漏。
- DNS 测试改为系统解析与 Cloudflare DoH 结果对照，判断是否被本地 DNS 改写；顶部给出「未见明显异常 / 发现 N 项需注意」结论。

## 7.9.0 — 管家执行过程可见：思考、动作与预计剩余时间
- 等待气泡改为实时进度卡：显示「处理中 N s · 预计还要 ~N s」，逐行列出「想：…（模型的下一步判断）」「做：动作名」「✓ 结果摘要」，每秒刷新计时与预估。
- 预估按本轮模型耗时与已完成动作的平均耗时动态计算，封顶 20 秒；完成后收起进度卡，给出最终答复与执行回执。

## 7.8.0 — 管家升级为观察-决策-行动智能体
- 每次提问改成最多 5 轮的智能体循环：模型给出动作 → 系统执行 → 观察结果回传给模型 → 模型继续判断下一步，直到 action=none 才收尾；重复动作会被拦，气泡显示 (1/5) 当前步骤。
- 系统提示新增智能体规则：先明确目标、看证据再动手，证据不足就问或直说，不编；每轮只输出一个动作，最终给用户说清判断、做了什么、下一步。

## 7.7.0 — 管家会先查证再下药
- 提示词重写：先取证据（status/diagnose/logs/delays/profile/probe/score/connections/privacy/vpn/drill 只读检查），再按病因选 1–2 个对症动作；不再一律 optimize/self_repair；闲聊不乱动。
- 单次回复可串联多个动作（action 用 | 分隔，最多 4 个，如 diagnose|restart_service、logs|delays|set_speed:节点名），按顺序执行并回显。
- 每次对话把实时快检（Brain.diagnose）摘要送入模型；新增动作 drill、probe、score、copilot。

## 7.6.2 — 英文适配补漏
- 聊天历史里的执行回执改为按当前语言保存与显示，英文界面不再夹中文（全面优化、配置修复等输出补了英文短语）。
- 英文模式下要求管家只用英文回答（提示词加强）。
- 首页大标题英文时自动缩到 28sp，不再把 FeiyuNetProxy 折成两行；副标题与聊天标题的角色爱称在英文界面也译成英文（Claude-sama / Hakimi）。

## 7.6.1 — 两位爱称改名
- Gemini 的社区爱称改为「哈基米」，Claude 改为「克大小姐」；首页副标题、聊天标题与导航标签同步。

## 7.6.0 — 文本跟着角色卡换社区爱称
- 首页副标题、底部「大肥鱼」标签、聊天页「大肥鱼 · 管家」标题，改为按当前角色卡显示社区爱称：大肥鱼（鲸鱼娘）/ 白龙娘（GPT）/ 克劳德娘（Claude）/ 双子星娘（Gemini）/ 千问大小姐（Qwen）/ 清言娘（GLM）/ 月之暗面娘（Kimi）/ 海螺少女（MiniMax）/ 阶跃娘（StepFun）/ 小G娘（Grok）。
- 爱称取自 aigengtu.com 角色百科；手动选角色卡或切换管家模型后，标题与标签同步变化；英文界面给对应英文名。

## 7.5.0 — Q 版头像换成站内官方 Q 版图
- 从 aigengtu.com 的角色 Q 版三视图里裁出 7 位（Claude、Gemini、GLM、GPT、Grok、Kimi、Qwen）的 Q 版圆头像；DeepSeek 从万圣节 Q 版群像里裁。MiniMax、StepFun 站内没有 Q 版，暂留卡片头像。
- 头像仍按角色卡选择逻辑切换（跟随模型 / 手动）。

## 7.4.0 — Q 版头像压缩与发布包体积
- Q 版头像改存 WebP（约 20KB/张，原来是 130KB/张），APK 从 7.8M 降到 7.0M，减少上传超时。

## 7.3.0 — Q 版管家头像
- 10 位 AI 娘各裁一张圆形 Q 版头像（从对应角色卡头部裁出、圆形蒙版），放入 drawable-nodpi/avatar_char_*.png。
- 聊天页头部头像、AI 气泡头像改为跟角色卡同一个选择逻辑：默认跟随管家模型，手动选了哪张角色卡就用对应头像，鲸鱼娘用原头像。

## 7.2.0 — 角色卡图包上线：按模型切换 + 手动切换
- 装进用户提供的 10 张 AI 娘角色卡（Claude / DeepSeek / Gemini / GLM / GPT / Grok / Kimi / MiniMax / Qwen / StepFun），全部放大到 1280 宽并锐化后打包。
- 角色卡默认跟随管家模型自动切换（模型名含 deepseek / gpt / claude / gemini / qwen / glm / kimi / minimax / step / grok 时匹配对应卡，认不出用鲸鱼娘）。
- 外观与主题里新增「角色卡」：跟随模型 / 鲸鱼娘 / 10 个 AI 娘，手动点选立即生效；首页立绘与聊天头像同步切换。

## 7.1.0 — 橙色主题修复与角色图白底清理
- 修复选「橙」仍显示青的问题：ThemeManager.apply 漏了 amber 分支，现已接上 ThemeAccent_Amber。
- 角色立绘重抠白底：连通区域去底后，再清掉发丝间、手臂内侧残留的纯白空隙（围裙区域保留），日/夜两套图都换新。

## 7.0.0 — 主题系统大翻新
- 修正「青」显示成橙色的问题：默认青色改为真正的青（日间 #0891B2、夜间 #22D3EE）；橙色单独保留为一个预设，不再占用青色。
- 所有界面、按钮、选中态、标签下划线、聊天气泡、弹窗、开关、节点面板统一走主题属性 accentColor，切换强调色后全局即时生效。
- 主题弹窗重做：显示模式（跟随系统 / 白天 / 夜间）+ 5 个强调色（青 / 紫 / 粉 / 绿 / 橙），每个颜色前有对应色点，当前项打勾。
- 新增 ThemeAccent_Amber 主题与 accentAmber 色；控件、组件和通知图标色不再写死橙色。

## 6.9.0 — 气泡对比度、选中态与版面细节
- 聊天气泡不再和背景同色：AI 气泡改为白色卡片（夜间深灰）+ 细描边 + 18dp 圆角 + 轻阴影，用户气泡改成橙红圆角块，两者一眼能分开。
- 顶部标签选中项加粗 + 2dp 下划线指示，切换时更明显。
- 首页「最近输出」加浅色底框，长输出更易读。

## 6.8.0 — 结果条可放大可关闭，英文再补一轮
- 更多功能页底部结果条：点文字或「放大」弹出可滚动的全文弹窗（带关闭按钮），右边有「×」可直接收起结果条。
- 英文补齐：输入框提示（搜索日志、聊天输入、「例如：开代理 / 切到香港 / 诊断」）、副驾建议尾句、事件自动化支持键整段、分享码导出/导入说明、诊断的「发现 / 建议一步」、暂停/游戏开关值、全角括号与「条」单位。
- 构建门禁：`build.sh` 先跑 `tools/i18n_audit.py --strict`，布局/Java 里新增的中文没进字典就编译失败，避免以后再漏英文。

## 6.7.0 — 英文补齐（新功能、动态输出与发布页）
- 新功能界面文案、弹窗与按钮补英文：革新实验各项、快照、消防演习、隐私体检、VPN 冲突、WebDAV、分享码、局域网控制台等。
- Ops / Brain / NetProxyCore / Extras 的动态输出加短语级翻译：体检报告、真实演练、评分周报、副驾建议、节点画像、连接看板、剪贴板/安装/修复回执，英文模式下不再夹中文。
- 局域网网页控制台页面按 App 语言显示中文或英文。
- GitHub Release 正文改成中英双语（中文段落 + 英文段落）。

## 6.6.0 — 结果条常驻 + 全局动效
- 更多功能页的执行结果不再是页面最底下的输出框：改成固定底部的结果条，点任何一项立刻显示「执行中…」再到结果，开着开发者模式也不会被顶到看不见的地方。
- 新增统一动效工具 Anim：按钮、行与导航按下缩到 0.96 再回弹（减速缓动），聊天气泡与日志刷新淡入上移，结果条滑入，全部时长 90–280ms。

## 6.5.0 — 自动驾驶真正常驻，配置写入都留快照
- 自动驾驶不再只靠界面刷新：新增 `netproxy-autopilot.sh` 守护进程（每 30 秒查 /api/v1/service，非 ready 且未手动暂停即重启，写日志），App 开关直接启停；开关标志 /data/adb/netproxy-autopilot.on，开机由 service.d 拉起。安装 / 更新后台组件时一并安装。
- 配置事务快照补全：改条件规则、改直连应用、开发者手改 netproxy.json / sing-box 配置前都会先快照，不再只有修复和最优有。

## 6.4.0 — 编辑排版风：换骨架，不只换色
- 导航从底部搬到顶部，四个文字标签直接切换页面；底部 dock 去掉。
- 首页主视觉改成大字号海报式：42sp「鲸鱼代理」、编号抬头、立绘靠右、细线分隔。
- 全应用改黑白灰底 + 橙红强调色（日间纸白 / 夜间墨黑），卡片改透明直角，区块之间用细线分割，按钮改直角描边。
- 标题系统改成编辑排版：区块标题小号等宽、页头 38–42sp，行标题 15sp。

## 6.3.0 — Material 3 风格材质
- 换掉深色描边玻璃材质：改成纯色调表面（tonal surfaces）——卡片/底栏/弹窗/输入框去描边、无渐变，按层级用不同色调的纯色面。
- 日间配色改为浅色中性底 + 白卡片 + 蓝色主色；夜间改为深灰底 + 深色卡片 + 亮蓝主色，去掉了原来的青紫霓虹。
- 按钮纯色胶囊（无渐变），圆角再放大（卡片 28dp、磁贴 20dp、行/输入 18dp、胶囊 20–26dp）。
- 首页主视觉去掉三层光环和光球，改成纯色大卡。

## 6.2.0 — 全部界面重构
- 首页：指挥舱主视觉、指挥台、运行状态 2×2 磁贴、游戏模式/代理控制/游戏列表/后台组件/最近输出分卡，层次重排。
- 更多功能：顶部 ABYSS / SETTINGS 抬头，分组卡片（自动化 / 配置与备份 / 系统 / 革新实验 / 开发者），行间距与标题统一。
- 聊天页：头像光晕、20sp 标题、胶囊设置按钮、底部快捷指令条与输入区重排。
- 日志页：24sp 标题、只在本机胶囊、筛选区与按钮区重排、卡片式日志区。
- 底部导航改成悬浮胶囊底座。

## 6.1.0 — 指挥台与自动驾驶
- 首页新增「指挥台」卡片：本地指令栏，输入一句话直接执行（开/关代理、游戏模式、切到某节点、诊断、体检、测速、周报、节点画像、连接看板、回滚、自修复、最优），不依赖 AI Key。
- 新增「自动驾驶」开关：开启后状态刷新发现 NetProxy 未就绪（且非手动暂停）会自动重启服务并重新读取状态。

## 6.0.0 — 首页主视觉重做（Abyss Deck）
- 主视觉改成指挥舱版式：更高的 296dp 卡片，背后加光球和两圈光环，鲸鱼娘放大并靠右，左侧标题放大到 34sp，顶部换成 ABYSS DECK // NETPROXY。
- 新增 bg_orb / bg_ring / bg_ring_inner 三个矢量底。

## 5.5.0 — 兼容修复与演练 pid 回落
- 分享码与 WebDAV 的 Base64 改用 android.util.Base64（原来用 java.util.Base64，Android 6–7 会直接崩，minSdk 23）。
- 真实故障注入取核心 pid 多字段回落：pid / worker_pid / core_pid / worker.pid，再不行用 pgrep -f sing-box。

## 5.4.0 — 视觉改版：深空蓝 + 电光青紫
- 重做日夜两套色盘：深空蓝底、更亮的青/紫强调色、分层卡片底色与描边。
- 卡片 22dp、行与输入框 14dp、按钮改成胶囊 26dp、弹窗 24dp、主视觉 24dp。
- 正文字号与间距微调，首页标题放大到 30sp、外边距统一 20dp。

## 5.3.0 — 守护核心存活检测
- netproxy-guard.sh 每轮先查 /api/v1/service 的 state，非 ready 且离线 45 秒即重启核心（原来只在百度通、IPv6 不通时才看，核心被杀要等最多 3 分钟）。
- 守护轮询从 60 秒改成 30 秒；脚本版本升到 7.1，App 会提示更新后台组件。

## 5.2.0 — 真实故障注入与 5.x 完善
- 消防演习分两档：体检式（只读）+ 真实注入（kill 核心，等守护自愈，最多 55 秒，超时手动重启补救并写清结论）。
- 事务快照保留最近 20 份，旧的自动清；一键最优配置前也自动快照，并把快照 ID 写进结果。
- 隐私体检新增出口国家（ipinfo）；AI 管家新增 privacy / vpn / profile / connections 动作。
- 5.x 新页面行、按钮、常见回执补齐英文。

## 5.1.0 — 事务快照、消防演习、隐私体检、VPN 冲突、节点画像、WebDAV 同步、连接看板
- 配置事务快照：配置修复前自动把 netproxy.json、sing-box 配置、条件规则、游戏列表留档到 /data/adb/netproxy-tx/<时间>，可按 ID 还原并重启 NetProxy。
- 网络消防演习（体检式）：一次检查 NetProxy API、204 探测、守护与条件守护、脚本文件与配置存在性，给出通过/异常清单。
- 隐私泄漏体检：出口 IP、IPv6 可达性、DNS 对照，提示 IPv6 直连泄漏风险。
- VPN 通道冲突：读系统 VPN 网络与 tun 网卡数量，判断是否有别的 VPN/加速器抢通道并给建议。
- 节点画像：按地区归类 Auto 组节点，标出到期/流量/官网伪节点，列出各区域最快与延迟前 5。
- WebDAV 同步：填地址与凭据后可上传/下载规则、定时、AI 记忆、游戏列表；凭据只存本机。
- 连接看板：从 Clash API 读当前活动连接，按流量排前 8 域名。
- 完善：配置修复结果写上事务快照 ID；新增行都配了英文词条与描述。

## 5.0.0 — 革新：网络副驾、体验评分、事件自动化、诊断、局域网控制台、分享码
- 网络副驾：按应用与节点统计成功率和耗时，给出「换节点 / 避开高失败节点 / 优先用某节点」的建议，确认后才会把 Speed 切过去。
- 体验评分与周报：每 5 分钟自动采样一次（也可手动「测一次」），按成功率和耗时给节点打 0–100 分，看近 7 天排行与小结。
- 事件自动化：条件守护新增「连上指定 WiFi」「打开指定应用」「最近 DNS 失败次数达到阈值」三种事件，以及 dryrun=1 干跑模式（只记日志不动手）。
- 网络诊断：一次读取服务、出口、Auto/Speed、暂停、root、脚本版本与日志错误行，给出问题清单和一步修复建议；AI 管家新增 diagnose 动作。
- 局域网网页控制台：手机开一个带随机 token 的本地网页，同一局域网的电脑浏览器可看状态、开关代理/游戏模式、重启与自修复；退出应用即停。
- 配置分享码：把规则、定时、AI 记忆、游戏列表压成 FY1. 开头的短码，带 SHA-256 校验；对方导入前会校验完整性。

## 4.3.3 — 更新说明按语言取随包日志、英文弹窗按钮不再被裁
- 更新弹窗的更新说明优先取随包 CHANGELOG（中文界面读中文、英文界面读英文）里对应版本的条目，取不到才退回 GitHub Release 说明，中文界面不再显示英文说明。
- 弹窗有两个以上按钮时改为纵向满宽排列，英文长按钮（Remove from direct / Add to direct / Cancel）不再互相挤压或把 Cancel 裁成「cel」。
- 「Current direct: （无）」补成英文「(none)」。

## 4.3.2 — 修更新说明里的 HTML 转义残留
- Atom 回退时 Release 说明先还原 `&amp;` 再还原其余实体，`-&gt;`、`&amp;` 这类不再露出来；`</li>` 转成换行。

## 4.3.1 — 修 Atom 回退取错版本号导致附件不显示
- GitHub API 被限流走 releases.atom 时，版本号改为从 `/releases/tag/<tag>` 链接取（URL 解码），不再把 Release 标题「FeiyuNetProxy 4.3.0」当版本号；标题存到 name。修复因此拿不到附件、不显示两个 APK 下载链接、同版本判断的问题。
- 补「最新版本」「发现新版本」及一批动态回执（开始下载/下载失败/一键最优/配置修复/自修复等）英文；应用内更新日志在英文界面改读 CHANGELOG_EN.md（构建时同步到 assets/changelog_en.md）。

## 4.3.0 — 英文适配与日志页按钮修复
- 英文：权限弹窗的状态行（通知/root/应用列表/网络）全部按当前语言拼；更新弹窗标题与同版本时改为「最新版本」和「当前版本 vX · 最新 vY」，不再误称发现新版本；日志页按钮文案缩短。
- 日志页四个操作按钮改为 2×2（刷新/复制、分享/清空）并单行 12sp，英文不再折行截断；AI 转发与自修复按钮同样单行。
- 仓库新增英文文档：README_EN.md、DISCLAIMER_EN.md、CHANGELOG_EN.md，中文 README 加语言切换链接。

## 4.2.1 — 适配 Android 17
- targetSdk 35 → 36（Android 16 行为基线），运行覆盖 Android 6–17；application 显式 resizeableActivity。
- 返回键改用 OnBackInvokedDispatcher（API 33+）回调，适配 Android 16/17 默认启用的预测性返回；非首页仍回首页，首页退出。

## 4.2.0 — 适配 Android 6 到最新版本
- targetSdk 30 → 35（Android 15），运行覆盖 Android 6–16；MainActivity 补 android:exported，满足 Android 12+ 安装要求。
- 全面屏改为统一 Insets：API 30+ 用 Window.setDecorFitsSystemWindows(false) + WindowInsetsController，API 23–29 用 layout flags；顶/底/刘海安全区由根布局按系统栏与刘海 insets 统一留白，不再依赖 fitsSystemWindows。
- 状态栏/导航栏透明且图标深浅随日夜模式，Android 15 强制沉浸式下不再顶到状态栏文字；导航栏对比遮罩关闭。
- 网格单元/图块/小组件/磁贴与 Android 15/16 权限与广播规则复核。

## 4.1.1 — 修内核版本显示尾巴与检查 403
- 当前内核版本显示清理末尾多余的 true/false（读缓存时也清理），旧版本留下的「sing-box 1.15.0-beta.6-reF1nd true」不再显示。
- 内核版本检查同样加 ETag 缓存 + 403/429/5xx 时退回 releases.atom 与上次缓存，不再直接报 HTTP 403。

## 4.1.0 — 管家更有活人味
- 重写系统提示词：嘴硬心软的鲸鱼娘管家，说话像手机聊天；给语气、场景、时间接话规则，附对话示例，限制客服腔与固定口头禅。
- 每次打开管家随机一句开场白，不再固定同一句。

## 4.0.5 — 管家报错更清楚，状态提示词加约束
- API 余额不足（Insufficient Balance）、Key 无效、限流、连不上，分别给出对应的中文/英文说明与处理建议，不再直接显示原始报错。
- 管家系统提示词补充：以实时读到的「当前网络状态」为准，旧日志和守护提示不能当作当前失败依据，避免误报「守护仍失败」。

## 4.0.4 — 修更新跳转：改为应用内下载，不再依赖浏览器打开 GitHub
- 「下载与源码」行改为在应用内拉取并展示最新 Release（始终显示，即使已是最新版本），附件包含 APK 与源码 zip，点附件直接用 DownloadManager 下载；源码 zip 用通用 MIME。
- 更新弹窗按钮改为「复制链接 / 打开发布页 / 关闭」；浏览器若要求登录 GitHub，可直接复制链接或应用内下载。
- 弹窗底部说明补充：发布页要求登录时改用应用内下载或复制链接。

## 4.0.3 — 修「05 当前前台」标签消失与包名挤行
- 该行标签改为固定占宽、值区权重填满并右对齐，最多两行、超出省略；当前前台是多个应用时不再把「05 当前前台」挤没。
- 前台应用显示改为应用名（如 DSH Go），拿不到名字才退回包名；超过两个显示「+N」。

## 4.0.2 — 更新日志跟随仓库
- 应用内「更新日志」改为读取随包打包的 CHANGELOG.md（构建时从仓库根目录复制），不再手写旧数组；打开即见最新版本条目，可滚动的分版本列表，另有「在浏览器查看完整更新日志」链接。
- 构建脚本自动同步 CHANGELOG.md → assets/changelog.md。

## 4.0.1 — 修检查更新 HTTP 403
- GitHub 匿名 API 有每小时限额：403/429 时改用 releases.atom 订阅源取最新 tag 与更新说明，再退回上次成功的缓存；请求带 ETag，304 不耗额度。
- 无 API 附件列表时，按 tag 直接拼出两个 APK 的下载链接（FeiyuNetProxy-<版本>.apk / -oldkey.apk）。
- 成功结果缓存到本机，限流时仍能显示上次查到的版本。

## 4.0.0 — 正式版：更新体验重做与细节打磨
- 应用内更新：检查更新显示当前版本 → 发现新版弹窗展示版本对比、可滚动更新说明、APK 附件与大小；点附件用系统下载管理器下载到 Download/FeiyuNetProxy/；「打开发布页」；每 24 小时最多静默检查一次并发通知。
- 新增「关于」：版本、GitHub 仓库 / Releases / 问题反馈 / 更新日志链接、开源许可与免责声明摘要。
- 新增长按桌面图标快捷方式：大肥鱼、日志、检查更新。
- 新增每日自动备份：设置导出到 Download/FeiyuNetProxy/auto-backup/，保留最近 7 份。
- 节点面板：延迟按快 / 中 / 慢 分色，当前节点与其延迟一眼可见。
- README 增加徽章，补全 Issue 模板与 CONTRIBUTING。

## 3.2.5 — 应用内更新体验重做
- 「检查更新」：先显示当前版本，检查后若发现新版，弹窗展示版本对比、Release 更新说明（可滚动）、各 APK 附件与大小，点附件直接用系统下载管理器下载到 Download/FeiyuNetProxy/，另有「打开发布页」。
- 自动检查：每 24 小时最多一次静默查询 GitHub Releases，发现新版本发通知（同一版本只提醒一次）。
- README 增加 Release / License / Stars / Android / 最近提交 徽章。

## 3.2.4 — 软件内加下载与源码链接
- 更多功能 → 系统新增「下载与源码」行，点击用浏览器打开 GitHub Releases 最新版本；「检查更新」弹窗里也加了「在浏览器打开 Releases」链接。
- 更新仓库默认填 guoweitong87-ship-it/netproxy，不必手填也能检查更新。

## 3.2.3 — 英文回执与输入提示
- 管家执行结果（已执行：…）过整句翻译；status 动作回执按当前语言拼（Service= / Exit= / Game= / Paused=）。
- 聊天输入框提示「对大肥鱼说…」补英文（Ask Dafeiyu…）。

## 3.2.2 — 英文补漏
- 补首页副标题、署名行、底部版权行、管家配置状态与执行结果等英文；内核版本号去掉 tail 的 true，超新内核串归一提取。

## 3.2.1 — 首页恢复版本信息
- 首页底部新增版本行：软件 vX · 后台组件 vY · 内核 Z；状态刷新、脚本版本更新、内核检查完成后自动更新。
- 更多功能「AI 记忆」弹窗恢复显示 App 版本与后台脚本版本。

## 3.2.0 — 去掉界面版本号 + 更新日志
- 首页底部不再显示版本号；「脚本版本 / AI 记忆」改名为「AI 记忆」，只展示 AI 记住的偏好（脚本更新提醒仍在首页横幅与提示里出现）。
- 更多功能 → 系统新增「更新日志」，内置 2.0.0 到 3.1.7 的中文摘要（动画、图标、全面屏、角色卡、修复、主题、滑动分页、内核提醒等）。

## 3.1.7 — 动画优化
- 页面首次进入时淡入并上移 16dp（280ms decelerate），首页状态 pill 与台词延迟淡入。
- 弹窗出现加缩放（0.94→1）+ 淡入 220ms。
- PagerLayout 的页面监听改为多监听列表，导航高亮与页面入场动画可并存。

## 3.1.6 — 大肥鱼专属图标
- 重做应用图标（mipmap 各密度）：深海渐变圆角底 + 霓虹圆环（网路节点与高光弧）+ 波光弧线 + Q 版大肥鱼（取自鲸鱼娘图集三视图正面，去除白底），与界面头像区分开，属于本应用自己的徽章构图。

## 3.1.5 — 全面屏与多屏适配
- PagerLayout 宽屏（≥600dp）时每页内容收窄到 600dp 并居中，平板/折叠屏不再整屏拉满。
- 窗口背景改用 bg_page，系统栏区域与页面背景连续；刘海屏设 SHORT_EDGES 安全区适配（API 28+）。
- 按日夜模式切换状态栏/导航栏图标深浅（白天深图标、夜间浅图标，API 23/26+）。

## 3.1.4 — 角色卡与背景融合
- 白天立绘改回透明原图（去掉图内圆角底板），不再出现一块矩形相框；由卡片背景负责衬托。
- bg_hero 重做为「渐变底 + 角色后的径向柔光」两层（heroGlow token）；白天 hero 渐变加深为 #B7DAF3→#D2E9FA→#EAF5FD，夜间加青色柔光，角色与背景融合。
- 白天 hero 左侧文字遮罩改为更柔和的 #F2ECF5F9→透明，左侧读字清楚、右侧立绘无接缝。

## 3.1.3 — 修白天模式游戏列表行黑底
- bg_row_pressed 之前写死深色（夜间值），白天模式游戏列表行仍是深底配深字看不见；改为引用 @color token（listPressed / rowSolid / rowStroke）。
- 更多列表箭头颜色改引用 @color/muted，不再写死灰色。

## 3.1.2 — 去掉卡片顶部蓝条、放大管家头像
- bg_card 移除顶部 2dp 青色装饰线，只留渐变底与描边。
- 管家页头部头像 40→56dp，助手气泡旁头像 26→34dp。

## 3.1.1 — 修白天模式鲸鱼娘被遮罩盖住
- 白天色板 fadeStart/fadeCenter/fadeEnd 误写成 6 位色（不透明），整张 hero 被亮青渐变盖住看不到立绘；改为 #AARRGGBB 半透明（#E6F4FAFF / #99F4FAFF / #00F4FAFF），立绘透出来。
- 首页状态格 01–05 编号补上（之前替换字符串没命中）。

## 3.1.0 — 二次元化界面元素
- 删掉「大肥鱼图包」菜单项，把 Q 版大肥鱼图做成界面元素：管家页头部头像、每条助手气泡左侧小头像、底部导航「大肥鱼」圆形头像。
- 白天/黑夜两套立绘：res/drawable/whale_girl.png 为浅色底版（柔光圆角背景 + 人物），res/drawable-night/whale_girl.png 为透明原图，白天模式也能看清。
- 首页 Hero 重排：标题 28sp、立绘 132dp、文字区右留白 146dp、副标题缩短为「大肥鱼（鲸鱼娘）· 自动选路」、署名行改「溟月 · 点击看署名」、去掉压暗的阴影；底部加 LIVE / AUTO ROUTE 小标签。
- 状态四格加编号 01–05；标题上方的信息与标签统一等宽字体。

## 3.0.0 — 大肥鱼图包
- 更多功能新增「大肥鱼图包」：内置 Q 版大肥鱼三视图、Q 版蓝女仆、三张 dsh-whale-girl-wallpaper 壁纸、大肥鱼扫除、站立大肥鱼共 7 张图，附作者署名与 CC BY-NC-SA 4.0 说明。
- 文案更正：大肥鱼就是鲸鱼娘，不再并列写成两个角色（「大肥鱼（鲸鱼娘）」）。

## 2.9.0 — 主题系统、日夜模式、大肥鱼
- 新增 ThemeManager：模式自动/白天/夜间（attachBaseContext 切换 uiMode，资源 values / values-night 两套色板），强调色四选（青/紫/粉/绿，自定义 attr accentColor + ThemeAccent_* overlay）。
- colors 全部 token 化（page/card/row/input/button/dialog/header/chip/hero 等），drawable 全改引用 token；Java 硬编码色值改走资源/主题色。
- 「更多功能 → 外观与主题」：显示模式与主题色选择，切后即时 recreate；提示行显示当前模式与色。
- 大肥鱼元素：首页 hero「DAFEIYU · NETPROXY」「大肥鱼 × 鲸鱼娘」、署名、管家页标题与欢迎语、AI 提示词、底部导航「大肥鱼」。

## 2.8.0 — 管家页滑不动修复 + Abyss Neon 主题
- 修 PagerLayout.hasHScroll：之前只要页面里有 HorizontalScrollView 就吞掉整页横滑（所以管家页滑不动），改为只有触点真正落在横向滚动区内才放行。
- 视觉换到 Abyss Neon：近黑底 #05070A、霓虹青 #00E5FF、紫蓝 #7B7CFF；圆角收紧（卡片 12dp / 行 8dp / 按钮 8dp / 弹窗 16dp），卡片顶部加 2dp 青色渐隐线，overlines 与 RowLabel 改等宽字体、字距加大。

## 2.7.0 — 去掉重复返回键，适配系统栏
- 管家 / 日志 / 更多功能三页顶部的「‹」返回键与监听删除，切页统一走底部导航与滑动；头部左边距调整为 16dp。
- activity_pager 根布局加 fitsSystemWindows，系统状态栏/导航栏不再压内容，底部导航条避开手势区。

## 2.6.1 — 修复横向滚动控件被 pager 抢手势
- PagerLayout 在 DOWN 时检查触点是否落在 HorizontalScrollView（管家快捷指令条等）里，若是则 MOVE 时不拦截，交给子控件横向滚动。

## 2.6.0 — 真正的滑动切页（单 Activity + PagerLayout）
- 四页合并进 MainActivity：新增 PagerLayout 手写 ViewPager（跟手拖动、松手吸附、速度惯性、边界阻尼），四页为同一 Activity 内的子视图，切页不再重建 Activity、不再闪。
- MoreActivity / ChatActivity / LogActivity 转为 MorePage / ChatPage / LogPage 页面类，共享 MainActivity；跨页跳转（日志转发给管家）走 openChatWithLog 直接切页；返回键与各页返回按钮回首页。
- NavBar 改为 bindPager：点导航平滑滚到对应页，滑动时高亮同步。
- 底部导航只保留一份（宿主布局），四页布局去掉各自的 include。

## 2.5.3 — 滑动切页与去重
- 四页之间支持左右滑动切换（fling 手势），切页用左右平移+淡入动画（slide_in_right/left、slide_out_left/right），不再硬跳。
- 首页删掉与底部导航重复的入口：AI 管家按钮、更多功能卡、打开运行日志按钮，导航只走底部导航栏。

## 2.5.2 — 列表式设置项
- 新增 RowItem 样式与 bg_list_item（透明底 + 底部 1dp 分隔线 + 按下高亮），更多功能页 22 个分组行改为列表项，不再每行一张圆角卡，分组内更像设置列表。

## 2.5.1 — 底部导航栏
- 新增四页共用底部导航条（首页 / 更多 / 管家 / 日志），矢量图标 + 文字，当前页高亮，点击切换 Activity 并结束旧页。
- 首页、更多功能、管家、日志四页接入导航条；补齐 4 个矢量导航图标与英文标签。

## 2.5.0 — 全 UI 重构（abyss 3.0）
- 设计 token 更新：更深的 #040A12 底、#0A1522 面板、#1A2E43 描边、#EFF6FC 文字、#6FE8FF / #7C7BFF 双强调色；新增 tile 色。
- 重写全部 drawable：卡片 20dp 圆角渐变、行/输入 14dp、按钮 14dp、弹窗 22dp、顶部渐变分栏条、胶囊 chip、圆形返回键、首页 Hero 渐变；新增 bg_tile 状态格。
- styles 增加 Overline / Card / Tile 样式；按钮统一 48dp 高与内边距；卡片标题 16sp。
- 首页 Hero 高度 284dp、立绘 150dp，状态四格换 tile 样式；四页卡片统一 16dp 内边距 / 12dp 间距；聊天页输入栏加渐变底，页面换渐变背景；弹窗配色同步新 token。

## 2.4.0 — 首页节点选择
- 新增 NodePanel 公共类，首页与更多功能共用节点面板：列出 Auto 节点与延迟，点节点选设为 Speed 或 Proxy，右上角刷新。
- 首页游戏模式卡把「一键最优配置」和「节点选择」并排成一行。

## 2.3.1 — 版本比较修正与后台组件更新提醒
- 版本比较改 semver 式：先比主版本，再比预发布后缀（beta/rc 小于正式版），当前内核 1.15.0-beta 不再被误报为比 v1.14.11 旧；内核版本号从输出中归一提取。
- 后台组件（脚本）同理：读 App 内脚本 SCRIPT_VERSION 与已装版本比较，有新版时首页横幅提示、更多功能版本行显示、首次发现发通知。

## 2.3.0 — 内核版本更新提醒
- 新增内核版本读取（API / clash /version / root 探测 sing-box）与更新检查：GitHub 拉最新 release 对比，有新版在首页显示横幅并在首次发现时发通知。
- 更多功能新增「内核版本」行：显示当前与最新版本，可重新检查。
- 启动时每 12 小时自动检查一次；使用提示加第 13 条。

## 2.2.1 — 禁止商用文案
- 署名弹窗末句改为「本应用禁止商用；一切要钱卖软件的都是骗子。」，英文同步；README 同步。

## 2.2.0 — 彻底脱离 DSH-Go 目录
- 导出的设置与游戏列表改写到 /sdcard/Download/FeiyuNetProxy/（netproxy-settings.json、game-list.txt）；导入优先读新目录，缺文件时兼容旧 DSH-Go 目录。
- 代理暂停标志改写到 /sdcard/Download/FeiyuNetProxy/proxy-paused；读取与清理兼容旧路径后移除。
- 后台脚本与安装脚本默认目录同步改为 /sdcard/Download/FeiyuNetProxy；使用提示与更多功能文案同步更新。

## 2.1.1 — 使用提示更新与折叠
- 使用提示重写为 12 条，覆盖首次权限检查、非系统应用多选与搜索、节点面板、导出导入设置、三级 AI 权限开关、状态缓存等 2.1.0 功能。
- 提示默认折叠为前 2 条，底部「展开全部（N 条）/ 收起提示」点击切换。提示与按钮补齐英文。

## 2.1.0 — AI 深嵌与分级权限
- AI 管家动作扩到全功能：新增 list_nodes、set_speed:节点、set_proxy:节点、add_game:包名、remove_game:包名、export_settings、import_settings、dev_on、dev_off，配合原有开关/自修复/规则/定时/记忆动作。
- 新增三级 AI 权限开关（设置 → 模型设置）：网络开关（代理、游戏模式、切节点，默认开）、规则与列表（自动开关、条件规则、游戏列表、定时，默认关）、高级操作（规则全文、直连应用、导入导出、开发者模式，默认关）；动作越权会被拒绝并提示去开启。

## 2.0.4 — 权限管理弹窗重排
- 权限管理弹窗底栏只留「关闭」；未授权的请求项（请求通知权限 / 请求 root 授权）改为正文下方可点行，已授权的显示灰色状态文字不再重复显示按钮。
- FeiyuDialog 新增 infoWithBody(title, body)。

## 2.0.3 — 确认添加按钮移到底栏
- 选择游戏 / 应用的「确认添加（N）」从列表底部移到弹窗底栏，与「取消」并排；不滚动也能点到。
- FeiyuDialog 支持 ok 按钮 tag 与 keepOpen()（空选时提示并保持弹窗不关）。

## 2.0.2 — comprehensive English pass
- 补齐结果、状态、权限、错误提示的英文词条（服务/出口/游戏模式/暂停/自修复、配置修复、全面优化、节点切换回执、导出导入等）与 tr() 前缀规则。
- 主界面 setText 的中文提示统一经 I18n.t；权限状态文本经 I18n.tr 逐行翻译；操作输出经 I18n.tr。

## 2.0.1 — 节点面板扩展
- 节点面板支持「刷新」重新读延迟；点节点可选「设为 Speed 节点」或「设为 Proxy 节点」，标题显示当前 Speed 与 Proxy 选择。
- 补英文：设为 Speed/Proxy 节点、切换 Speed/Proxy、刷新。

## 2.0.0 — 节点面板与设置备份
- 更多功能新增「节点面板」：列出 Auto 组节点与实测延迟，点选即切 Speed 节点。
- 新增「导出设置 / 导入设置」：规则、定时、AI 记忆、开发者模式、更新仓库与各开关导出到 Download/DSH-Go/netproxy-settings.json 并可读回。
- NetProxyCore 新增 autoNodes、setSpeedNode、setProxyNode、currentSelection。

## 1.0.6 — 更多功能行箭头
- 更多功能页所有可点行右侧加统一箭头（ic_chevron），标题撑满行宽，一眼能看出可点。

## 1.0.5 — 应用列表多选确认
- 选择游戏 / 应用改为勾选多选：点行切换 ☐ / ☑，不立即加入；底部「确认添加（N）」统一写入，空选会提示先勾选。
- 行文本、确认数量与提示补齐英文。

## 1.0.4 — 仅非系统应用与选择卡顿
- 应用选择只列非系统应用（排除 FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP），应用名在后台线程读取并排序。
- 点列表项先关弹窗，再后台写包名并刷新，避免点击卡顿。

## 1.0.3 — 应用搜索与权限管理
- 「选择游戏 / 应用」弹窗新增搜索框，按应用名或包名实时过滤。
- 新增 Perms 权限管理：首次启动弹权限检查（通知、root、应用列表），一键请求通知权限与 root；「更多功能 → 权限管理」可随时查看状态并重新申请。

## 1.0.2 — 选择应用与输入框
- 游戏列表「选择」改为可选「全部应用 / 仅游戏」，列出已安装应用（游戏带 🎮 标记），点选即加入列表。
- 包名输入框加高到 46dp、文字 14sp，添加/选择按钮同高。

## 1.0.1 — 修提示错位与英文
- 游戏模式卡里误挂了 txtGameHint，导致英文/中文都显示成游戏列表那句提示；改成静态说明，txtGameHint 挪回游戏列表卡。
- 补新首页缺的英文：关闭后只认下方游戏列表、关闭后 Speed 节点在 NetProxy 里手选、待检测、更多功能副标题（含开发者）。

## 1.0.0 — 正式版，界面重构
- 版本号改为 1.0.0（versionCode 100），作为正式版。
- 首页重排：顶部胶囊进状态行；主视觉缩为 300dp、立绘 158dp、文字区右侧留白；运行状态改为四宫格（代理服务、出口节点、游戏守护、暂停状态）加一行当前前台；游戏模式卡片把两个自动开关收进同一张卡，代理开关与一键最优归位；游戏列表、后台组件、更多功能、最近输出、使用提示依次成卡。
- 更多功能页加 ABYSS / SETTINGS 顶标，标题 26sp；聊天页与日志页标题栏加 ABYSS / BUTLER、ABYSS / LOGS 顶标。

## 7.9.1 — UI consistency pass
- 日志页与管家页头部换成渐变分栏条（bg_header），返回键改圆形按钮（bg_circle），标题统一 17sp。
- 更多功能页返回键改圆形按钮；聊天快捷指令改胶囊条（bg_chip），输入框高度 48dp。

## 7.9 — remaining dialogs & hero polish
- 语言选择、选择应用/选择游戏、日志页一键自修复确认改用 FeiyuDialog 深海卡片样式，不再出现系统灰色弹窗。
- 首页主视觉：立绘缩到 170dp、文字区右侧留白，英文标题不再压到人物；标题 30sp 允许两行。

## 7.8 — model picker
- 管家设置里新增「选择模型」：按当前接口地址与 API Key 从 /models 拉取模型列表（按名排序）点选即可填入，失败时给常用模型兜底；上方手动输入框保留。
- AiManager 增加 fetchModels(baseUrl, apiKey)。

## 7.7 — developer mode
- 更多功能页新增「开发者」分区：开发者模式开关（默认关，开启需确认），开启后可编辑 netproxy.json、sing-box 配置、条件规则，清空定时与延迟历史。
- 编辑配置先备份 .bak，校验 JSON，写回后重启 NetProxy；内容非法直接拒绝。
- 开发者模式下 AI 管家可用 rules_set:、direct_add:、direct_remove:、clear_schedules、clear_delays；未开启时一律拒绝。
- 补齐英文文案。

## 7.6 — AI butler upgrade
- More actions: auto_detect_on/off, auto_node_on/off, rollback, status, logs, delays, rules_on/off, export_games, import_games, check_update.
- System prompt carries Auto node, auto-detect / auto-node switches, script version and schedules.
- Two new quick chips (Optimize, Logs), Clear chat in settings, one network retry in AiManager.

## 7.5.2 — multi-line message translation
- I18n.tr now splits multi-line messages and translates each line, so script version / AI memory dialogs and other multi-line results are fully localized.

## 7.5.1 — English coverage for 7.x screens
- Add English entries for the More features page, dialogs, cache/version/update hints and Extras result texts.
- Translate dynamic prefixes (current direct, recorded at, script version, repo, last state, failed/added/removed/exported/imported and similar).
- MoreActivity re-applies localisation after async results and hint refreshes.

## 7.5 — tip font size fix
- 使用提示的 Spannable 字号误把 dp 值传给 AbsoluteSizeSpan(…, true)（该参数本身按 sp/dip 解释），导致文字被二次放大；改回 13sp 编号 / 12sp 正文。

## 7.4 — text clipping fixes
- 使用提示改成每条一个独立 TextView 卡片（编号加粗青色 + 正文），不再用横向权重布局，折行后不再被裁掉半个字。
- 弹窗正文区域加最高 55% 屏高滚动，长确认文案、日志摘要在小屏/大字号下也不会被切掉。

## 7.3 — tips & dialog UI
- 使用提示改为带编号圆角徽章的列表（10 条，深浅底 + 青色数字），不再是纯文字堆叠；英文同改。
- 新增 FeiyuDialog：统一深海底色圆角卡片弹窗（标题圆点、正文、主/次按钮），替换 MainActivity、MoreActivity、LogActivity、ChatActivity 的默认 AlertDialog 提示、确认与输入框。
- 确认框按钮：危险/普通操作统一走同一套样式；英文按钮与标题补齐。

## 7.2 — tips updated for 7.x features
- 使用提示新增第 8–10 条：更多功能里的条件切换/分应用直连/延迟历史/导入导出/回滚对比/更新检查，守护通知与状态缓存，AI 记忆与定时、回滚流程。
- 英文文案同步补齐。

## 7.1 — redesigned more-features UI
- 主页新增「更多功能」卡片入口，进入独立的 MoreActivity 页面（深海底色 + 分组卡片：自动化 / 配置与备份 / 系统），不再用系统默认 Button 和列表弹窗。
- 自动切换规则、分应用直连、检查更新改为带样式输入框的对话框；页面底部有结果区显示执行输出。
- 补充更多功能页的英文文案。

## 7.0 — stability, conditions, AI memory
- Guard alerts: notification when the guard daemon is stopped; auto-restart guard and game-auto when root is available (temporary root).
- State cache: last good service/proxy/daemon summary with timestamp, shown when the API is unreadable.
- Script/App version check: daemons report `script=7.0`, App compares with its own version.
- Condition rules (`auto-rules.sh`): Wi-Fi/cellular, night window, low battery → proxy_on/proxy_off/game_on/game_off, edited in the App ("更多功能" → 条件自动切换规则), persisted in `/data/adb/netproxy-auto-rules.conf`.
- Delay history: records Auto group latency per refresh to App prefs and `/data/adb/netproxy-delay-hist`; nodes that got 1.5x slower than their previous reading are cooled (avoided) when picking the fastest node.
- Game list export/import via `/sdcard/Download/DSH-Go/game-list.txt`.
- One-tap rollback: restore `netproxy.json.bak` and sing-box `config.json.bak`, restart NetProxy.
- Config diff against `.bak` for netproxy.json and sing-box config.json.
- Update check from GitHub releases (repo owner/name configurable).
- Per-app direct rules: add/remove package names in a direct rule (written with `.bak` backup, restarts NetProxy).
- AI butler: preference memory (`remember:`), natural-language schedules (`schedule:HH:MM action`), action results now include elapsed ms.
- App action log now includes duration for config repair, self-repair and one-tap optimal.

## 6.1 — tips and app action log
- Add two usage tips explaining One-tap optimal setup and Config repair, backup and non-reset behavior.
- Log one-tap optimal, config repair and self-repair actions to `/data/adb/netproxy-app.log`.
- Add「应用记录」source to the log viewer; forwarding to AI includes this source too.

## 6.0 — unified full optimisation
- 「一键最优配置」now runs the safe configuration repair first (with backup), then applies runtime optimal routing.
- AI action `optimize` now performs the full safe repair + routing pass; `config_repair` remains config-only.
- One tap reports config changes, DNS/IPv6 checks and runtime policy result; DNS, IPv6 and routing rules are never reset.

## 5.6 — richer config repair
- Config repair now also fills missing Auto interval/tolerance/idle_timeout/url fields.
- Ensures Google Play/Google service packages exist in the Play package rule (if a Proxy package rule is present), and reports IPv6 route-rule state.
- Missing IPv6 route/rule or Play rule remains a reported targeted issue; DNS/IPv6/routing rules are not reset.

## 5.5 — one-tap optimal setup & safe config repair
- Add「一键最优配置」in the proxy card and AI action `optimize`: clear pause, ensure service, Proxy=Auto, fastest measured Speed node, clear game lock and start guard.
- Add「配置修复」button beside Self-repair and AI action `config_repair`: repair `auto_start=false`, remove `block` from Auto, fill Auto fake-node `exclude` if empty; report DNS DoH/strategy/IPv6 group; do not reset DNS, IPv6 or routing rules.
- Configuration writes back up the old file to `<file>.bak` first; neither action rewrites unrelated NetProxy settings; both restart NetProxy and start the guard after config changes.

## 5.4.1 — documentation
- Add a section on prior NetProxy configuration repair work and clarify that one-click self-repair only performs safe runtime actions; config-layer fixes remain targeted.

## 5.4 — persistent AI chat
- Save the last 80 user/assistant messages to app-private `files/ai_chat.json`; restore them when the butler screen opens.
- Only the most recent 12 messages are sent to the model as context; each message is clipped to 8000 characters.

## 5.3 — English layout fixes
- Correct singular/plural for game-list counts (`1 item`, not `1 items`).
- Move Self-repair to its own row so Start guard / Refresh status no longer wrap in English.

## 5.2 — multilingual
- Add EN / 中文 language button; persisted in app settings; default follows system language.
- Runtime localisation of main UI, log viewer, butler UI, tiles and widget; AI gets an English reply instruction when English is active.
- Log contents and raw root output remain in their original language.

## 5.1 — performance pass
- Status refresh no longer calls proxy-switch.sh or the heavy game-auto status; uses native API state + new `game-auto.sh lite` (no Clash API request).
- AI log excerpt reduced to last 30 lines each / 3500 chars to cut tokens and context size.
- Everything from 5.0 retained.

## 5.0 — AI log forwarding & self-repair
- Add「转发给 AI 管家」and「一键自修复」in the log viewer.
- AI butler optionally receives recent log excerpts; add actions `restart_service`, `clear_pause`, `self_repair`.
- Add AI self-repair and log-sharing switches to butler settings (default on).
- Add an in-app one-key self-repair button to the backend components card.

## 4.10 — persistent switches
- Store logging / auto-detect / auto-node switches immediately in app-private SharedPreferences; mirror to root files for daemons.
- Read UI state from preferences instead of re-reading root files on every refresh; migrate old root-file values once.
- Root grant syncs preferences to daemons; no settings reset after closing the log page or the app.

## 4.9 — log viewer manual refresh
- Remove 3-second auto refresh; logs update only on open, tab switch, or pressing 刷新.
- Remove text selection/focus from log view so Android cannot move the scroll position on text changes.

## 4.8 — log viewer scroll
- Stop auto-scrolling on the 3 s live refresh; scroll to the end only on first load / source tab switch.

## 4.7 — log viewer
- Add in-app log viewer with source tabs, search, error-only filter, copy/share/clear and log switch.
- Add 256 KB / 800-line rotation to game-auto.log and netproxy-guard.log.
- Log root reads/writes moved off the UI thread.

## 4.6 — logging switch & tips
- Add「保存运行日志」switch; background daemons honor `/data/adb/netproxy.logging` and skip writing logs when off.
- Add「使用提示」card with first-run, manual list, auto-node, quick-entry, logging and AI hints.
- Requires one backend component update.

## 4.5 — GitHub readiness / compatibility
- Detect KernelSU/SukiSU, APatch, Magisk and system su paths; add their busybox/PATH locations to root scripts.
- Read the NetProxy API port from `netproxy.json` in the native core.
- Fall back to legacy shell control scripts if native NetProxy API calls fail.
- Broaden foreground-app detection across Android versions and OEM dumpsys formats.
- Add README, MIT code license, changelog, build script, `.gitignore`; remove unrelated asset scripts.
- None of this rotates or writes the user's NetProxy API key.

## 4.4 — root authorization
- Add root status row and root request button; startup check; in-app explanation dialog; retry.

## 4.3 — auto switches
- Add independent toggles for automatic game detection and automatic fastest-node selection.
- Persist settings under `/data/adb/game-auto.auto-detect` and `/data/adb/game-auto.auto-node`.

## 4.2 — visual overhaul
- New deep-sea gradient, full-width hero, glass cards, new typography, button gradients, entrance/pulse animations. No image generation; existing illustration and local vector shapes.

## 4.1 — auto network
- Automatically pick the fastest Speed node from measured `url_test_delay`; refresh periodically and on download.
- Game auto download/latency switching; Auto URLTest for low latency; guard self-healing.
- Game list is optional; system game category recognition.

## 4.0 — AI butler
- Whale-girl chat screen; reads status; executes proxy and game-mode actions through native core.
- OpenAI-compatible endpoint, model and key stored locally.

## 3.1 — home widget
- Add the「鲸鱼代理」home-screen widget with proxy and game-mode toggles.

## 3.0 — system integration
- Add Quick Settings tiles「代理开关」「游戏模式」.
- 8-second foreground auto refresh and subtle whale-girl float animation.

## 2.1 — local API cleartext fix
- Allow local cleartext HTTP to 127.0.0.1; the native core had been blocked by `usesCleartextTraffic=false`.
- Keep INTERNET permission and direct local API access.

## 2.0 — native control
- Add NetProxyCore: direct NetProxy `/api/v1` service status, policy groups, proxy switch and game mode.
- Remove shell text-output round trips for status/toggles; keep root for config, pause flags, foreground and game list.
- Requires backend component update.

## 1.11 — picker and reliability
- Installed-app picker for the game list.
- Root command 30 s timeout; resume refresh; footer version label.

## 1.10 — new icon
- Pure geometric whale-tail logo icon built from scratch.

## 1.9 — badge icon
- Circular whale-girl badge icon (later replaced by 1.10's vector logo).

## 1.8 — status detection fixes
- Use busybox wget for local HTTP (nc request EOF caused 408); add sleep-nc fallback.
- Show preparing/starting/stopping labels; fix「代理服务 状态未知」root cause.
- Requires backend component update.

## 1.7 — game mode state
- Read game-mode state from `/data/adb/game-mode-status`; show proxy service as off when paused.

## 1.6 — switch and status fixes
- Game-mode switch usable when daemon is running or exit node is known.
- Show「状态未知」instead of false「未安装 / 不可用」.
- Unify manual and auto game-mode state; restore previous node and pause auto re-entry.
- Show self package as「本应用」.

## 1.5 — component copy fix
- Fix install「复制失败：geoid_map」by copying an explicit asset list.
- Fix refresh race that dropped a pending refresh.

## 1.4 — transparent illustration
- Remove the white background from the whale-girl illustration and composite on dark cards.
- Fix white square inside the launcher icon.

## 1.1–1.3 — early UI
- Dark cards and whale-girl hero iterations; normal and oldkey signature builds; white-background portrait in 1.3.

## 1.0 — initial APK
- Standalone APK: install/update backend components, start guard, refresh status, game mode, proxy on/off, manual game list, whale-girl hero, root scripts.
- First root operation prompts the root manager.
