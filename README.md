# 鲸鱼代理 · FeiyuNetProxy

当前版本 2.0.0。

给已 Root 的 Android 手机用的 NetProxy 控制台。把代理开关、游戏模式、节点选择、后台守护和鲸鱼娘 AI 管家放进一个 App 里。

> 本应用禁止商用；一切要钱卖软件的都是骗子。鲸鱼娘立绘采用 CC BY-NC-SA 4.0，详见文末署名与许可。

## 功能

- **一键最优配置**：先做安全配置修复（备份、auto_start、Auto block/伪节点/测速参数、Play 分流包名补齐，DNS/IPv6 只报告不改），再清代理暂停、必要时启动 NetProxy、Proxy 设为 Auto、从 Auto 组实测延迟中选最快节点切到 Speed、清除游戏锁定并拉起守护；不会重置 DNS、IPv6 或分流规则。
- **轻量刷新**：主页每 8 秒的状态读取走原生 API；后台只做 `game-auto.sh lite` 前台/守护判断，不再每次刷新去跑 Clash API。
- **原生控制核心**：直接调用本机 NetProxy `/api/v1`，读取服务状态、Proxy/Auto/Speed 策略组，执行开启/关闭代理、切换触发 Selector、游戏模式。
- **自动游戏模式**：按系统 `CATEGORY_GAME` 自动识别游戏；进入游戏固定低延迟节点，大流量下载时切到实测最快的 Speed 节点，下载结束切回 Auto。可关掉「自动识别游戏」，只认手动游戏列表。
- **自动选节点**：从 Auto 组的 `url_test_delay` 中挑最快节点切到 Speed；空闲时每 5 分钟校对一次，下载触发时也校对。可关掉「自动选择最快节点」，改由你在 NetProxy 里手选。
- **手动游戏列表**：输入包名添加，或从已安装应用里选择；列表中的包名始终优先。支持移除。
- **代理服务**：关闭代理时写暂停标志，后台守护不会自动拉起；重新开启时清除。
- **后台守护**：`netproxy-guard.sh` 检测服务并自愈重启，`game-auto.sh` 负责前台识别与自动游戏模式；不依赖 DSH Go。
- **系统入口**：桌面小组件、快捷设置磁贴「代理开关」「游戏模式」。
- **root 授权窗口**：启动时检测 root，未授权会弹出说明并触发 `su`，由已安装的 root 管理器弹出授权；后台组件卡内也有「请求 root 授权」。
- **运行日志开关**：后台组件卡内可关闭 `game-auto.log` 与 `netproxy-guard.log` 的写入；设置在 App 私有 SharedPreferences 与 `/data/adb/netproxy.logging` 各存一份，跨页面、跨重启保留。
- **配置修复**：检查并修正 `auto_start`、Auto 组内 `block`、Auto 伪节点 `exclude`、Auto 测速间隔/容差/空闲回收/测速地址缺失，补齐 Google Play 分流包名；报告 DNS DoH/策略、IPv6 组和 IPv6 路由状态，不重置 DNS、IPv6 或分流规则；写入前备份为 `.bak`，随后重启 NetProxy 与拉起守护。
- **日志转发与自修复**：日志页可把当前筛选结果发给 AI 管家；聊天默认附带最近日志摘要；AI 可执行重启服务、清除暂停、一键自修复、一键最优配置、配置修复；后台组件卡和日志页也有一键自修复。AI 自修复、最优配置与配置修复受「允许 AI 自修复」开关控制；日志转发可在管家「设置」里开关。
- **日志查看器**：主页「打开运行日志」进入；「游戏模式 / 代理守护」两个来源、搜索、只看异常、3 秒自动刷新、复制、分享、清空；日志文件超过 256 KB 自动裁到最近 800 行。
- **7.9.1 UI 统一**：日志/管家/更多功能页共用头部渐变条与圆形返回键，聊天快捷指令改胶囊条。

**7.9 弹窗与主视觉**：语言、应用选择、日志自修复确认全部改用 FeiyuDialog；首页立绘与文字错开，英文标题不压人物。

**7.8 模型选择**：管家设置里可从接口 /models 拉取列表点选模型，失败退回常用模型，手动输入框保留。

**7.7 开发者模式**：更多功能页新增开发者分区，可编辑 netproxy.json / sing-box 配置 / 条件规则，改前自动 .bak 并重启；开发者模式下 AI 管家可用 rules_set: 等规则类动作。

**7.6 管家升级**：动作扩到 20 余个（自动识别/自动选点开关、回滚、状态、日志、延迟、规则开关、游戏列表导入导出、检查更新）；新增「一键最优」「看日志」快捷指令；设置里可清空对话；网络失败自动重试一次。

**7.5.2 多行文案翻译**：`I18n.tr` 支持按行拆分翻译，多行弹窗（脚本版本 / AI 记忆等）也会全英文。

**7.5.1 英文补全**：更多功能页、弹窗、提示与结果文本补齐英文，动态前缀也翻译。

**7.5 字号修复**：使用提示编号 13sp、正文 12sp，修复上一版被放大两倍的问题。

**7.4 文字裁切修复**：使用提示改为逐条卡片、行高自适应；弹窗正文超过 55% 屏高可滚动。

**7.3 提示与弹窗界面**：「使用提示」改为带编号徽章的列表；提示/确认/输入弹窗换成统一的深海圆角卡片样式（FeiyuDialog）。

**使用提示**：7.2 起含 7.x 新功能说明（更多功能、条件规则、分应用直连、延迟历史、回滚、AI 记忆与定时）。主页底部有首次安装、自动识别/手动列表、自动选节点、快捷入口、日志与 AI 管家，以及 6.0 起的一键最优/配置修复说明。
- **应用操作日志**：一键最优配置、配置修复、一键自修复会写入 `/data/adb/netproxy-app.log`；日志页新增「应用记录」来源，与游戏模式、代理守护并列。
- **AI 对话留存**：最近 80 条用户/管家消息保存在本机 `files/ai_chat.json`，关闭页面或重启 App 后恢复；发给模型时只带最近 12 条上下文。
- **鲸鱼娘 AI 管家**：对话读取当前状态，并可执行开/关代理、开/关游戏模式。支持 DeepSeek 与任意 OpenAI 兼容接口；模型需返回 `{ "reply": "...", "action": "none|proxy_on|proxy_off|game_on|game_off" }`。
- **多语言**：右上角 `EN / 中文` 切换，支持简体中文与 English；语言写入本机设置，切换后主界面、日志页、管家页、磁贴和桌面小组件跟随；AI 管家在英文界面会收到英文回复指令。
- **界面**：深海蓝渐变、鲸尾徽标、全宽主视觉、动态台词、自动刷新与基础动效。

## 环境要求

- Android 6.0+（`minSdkVersion 23`，`targetSdkVersion 30`）。设计目标 Android 6–15；不同厂商 ROM 的前台识别和后台限制仍需真机验证。
- 已 Root：Magisk、KernelSU / SukiSU、APatch 等 root 管理器均可尝试；App 会探测 `/data/adb/ksu/bin/su`、`/data/adb/ap/bin/su`、`/data/adb/magisk/su`、`/system/bin/su` 等路径。
- 已安装并运行 NetProxy。App 通过 root 读取 `/data/adb/netproxy/config/netproxy.json` 的 `api.secret` 及 `api.listen` 端口；不会修改或轮换你的密钥。默认端口 9090，`api.listen` 存在时会读取实际端口。
- 后台守护脚本按默认端口 9090（NetProxy API）和 9092（Clash API）编写；若你改过端口，需要自行改脚本里的地址。
- 临时 root 可用，但重启后 root 不在时守护不会运行；需要重新取得 root 后再安装/启动后台组件。
- AI 管家可选，需要一个 OpenAI 兼容接口的 Key；不配置 AI 也能完整使用网络功能。

## 适配说明

| 项目 | 处理 |
| --- | --- |
| root 管理器 | App 探测 KernelSU、APatch、Magisk、系统 su 多路径；安装与环境脚本补充 `/data/adb/ap/bin`、`/data/adb/magisk` 等 PATH 与 busybox 探测。 |
| NetProxy API | 原生核心读取 `netproxy.json` 的 `api.secret` 与 `api.listen` 端口；不再写死 9090。遇到旧版接口或原生调用失败时，代理/游戏模式操作会回退到 `proxy-switch.sh` / `game-mode.sh`。 |
| 前台应用识别 | 同时尝试 `topResumedActivity`、`mResumedActivity`、`ResumedActivity`、`mFocusedApp`，失败时回退 `dumpsys activity top` 和 `dumpsys window`，覆盖不同 Android 版本/厂商输出格式。 |
| Android 版本 | `minSdk 23`；UI、root 授权、Widget、QS Tile 均按 API 兼容处理。Android 12+ 的 PendingIntent 已使用 `FLAG_IMMUTABLE`。 |
| 快捷入口 | QS Tile 服务需要 Android 7.0+；低版本系统会忽略。桌面小组件按 RemoteViews 兼容布局实现。 |
| 屏幕 | 主页 ScrollView、dp 单位，手机竖屏优先；横屏/平板未单独设计，但可滚动使用。 |
| 签名 | 正常签名与 oldkey 签名双包；1.0 或 oldkey 用户装 `-oldkey` 包。 |

**未验证项**：不同厂商 ROM 的后台保活、临时 root、所有 NetProxy 版本的 API schema，均未逐机测试。遇到问题请附「最近输出」、Android 版本和 root 管理器型号。


## 代理配置修复经验

除 App 本身的功能外，项目前期的 NetProxy 实际排障与定点修复包括：IPv6 泄漏接管与 IPv6 自动测速组、DNS 劫持/DoH、Google Play 与 Google 服务分流、Auto 组里的 block 与到期/伪节点、管理 API 密钥热重载、`auto_start`、eBPF 预检、临时 root 下的守护启动、API 端口与节点质量、OEM 前台识别。

App 内的「一键自修复」做的是安全动作：清除暂停标志、重启 NetProxy 核心、清理游戏暂停并拉起守护。IPv6、DNS、分流规则、Auto 组和节点列表这类配置层修复按具体日志定点处理，不在 APK 里自动改配置，以免破坏现有代理配置。

## 安全与密钥

- APK 不内置 NetProxy 密钥，也不内置 AI Key。
- NetProxy 管理密钥由 App 以 root 读取本机 `netproxy.json` 后放在内存中；不写日志、不发送给 AI 接口、不写入 App 私有存储。
- AI Key 保存于 App 私有 `SharedPreferences("ai")`，仅本 App 可读（root 仍可读）。若把 APK 发给别人，对方必须填自己的 Key；不要把你自己的 Key 分给其他人，也不要写进 APK。
- App 设置了 `usesCleartextTraffic=true` 以访问 `127.0.0.1` 的本机 API；AI 接口请使用 HTTPS。
- 本 App 不会改 NetProxy 的配置、端口或密钥。多个客户端同时改 Proxy/Speed 属于共享状态竞争，后写覆盖先写；需要严格并发控制时，请关闭「自动选择最快节点」或约定唯一控制者。

## 构建

需要：JDK 8+（当前用 17）、Android SDK platform 23 与 platform 35 的 `android.jar`、`aapt`、`zipalign`、`apksigner`、`d8.jar`。

仓库提供 `build.sh`。示例：

```bash
export ANDROID_JAR="$HOME/android/platforms/android-35/android.jar"
export PLATFORM23_JAR="$HOME/android/platforms/android-23/android.jar"
export BUILD_TOOLS="$HOME/android/build-tools/35.0.0"
export AAPT=aapt                 # 若使用 aapt2，请自行调整参数
export KEYSTORE=debug.keystore
export KEYSTORE_PASS=android
export KEY_ALIAS=androiddebugkey
export KEY_PASS=android
./build.sh
```

旧签名兼容包：

```bash
OLD_KEYSTORE=feiyu-debug.keystore OLD_KEY_ALIAS=androiddebugkey ./build.sh
```

没有 keystore 时可用 `keytool -genkey -v -keystore debug.keystore -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=Android Debug,O=Android,C=US"` 生成。

构建产物输出到 `build/`，再按需要复制到手机。请不要提交 keystore、API Key 或私人配置。

## 使用

1. 安装 APK。若手机里已装 1.0 / oldkey 签名的版本，请用 `-oldkey` 包。
2. 打开 App，按提示在 root 管理器中允许授权。
3. 确保 NetProxy 已运行、管理 API 开启。
4. 点「安装 / 更新后台组件」，把守护脚本与 `adbtool.jar` 复制到 `/data/adb` 并启动。
5. 在主页看状态；游戏列表可手动添加；快捷设置里可添加「代理开关」「游戏模式」磁贴；桌面可添加「鲸鱼代理」小组件。
6. AI 管家：点主页的「鲸鱼娘 · AI 管家」→ 右上角「设置」→ 填接口地址、模型、API Key。

## 项目结构

```
src/com/feiyu/netproxy/    App 源码（MainActivity、NetProxyCore、AiManager、ChatActivity、Tile/Widget 等）
assets/                    安装器、守护脚本、adbtool.jar、鲸鱼娘署名与许可
res/                       布局、颜色、样式、图标、主视觉
AndroidManifest.xml        清单（minSdk 23 / targetSdk 30）
build.sh                   无 Gradle 的构建脚本
CHANGELOG.md               版本记录
```

## 署名与许可

- 鲸鱼娘形象「溟月」：原型 上善无形 / 上善；DeepSeek 拟人化二次设计 ZipZipPipe；社区图集整理 `Iphsiibl/deepseek-whale-girl-gallery`、`TreapGoGo/deepseek-whale-girl`、`bloodarea/dsh-pets`。
- 图片许可：**CC BY-NC-SA 4.0**。本 App 禁止商用；一切要钱卖软件的都是骗子。不得将形象用于商业用途。完整文本见 `assets/WHALE_GIRL_LICENSE.md`，署名见 `assets/WHALE_GIRL_ATTRIBUTION.md`。
- 代码许可：MIT，见 `LICENSE`。第三方素材仍按其各自许可使用。

## English

FeiyuNetProxy is a local NetProxy control panel for rooted Android devices: native NetProxy API control, automatic game detection, automatic fastest-node selection, manual game list, root authorization prompt, Quick Settings tiles, home widget, and an optional whale-girl AI butler compatible with OpenAI-style APIs. It reads the NetProxy management secret from the device configuration via root and never embeds or uploads keys. The whale-girl artwork is CC BY-NC-SA 4.0; code is MIT.
