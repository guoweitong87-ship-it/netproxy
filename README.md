# 鲸鱼代理 · FeiyuNetProxy

**简体中文** | [English](README_EN.md)

[![Release](https://img.shields.io/github/v/release/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/releases/latest)
[![License](https://img.shields.io/github/license/guoweitong87-ship-it/netproxy?color=00b4d8)](LICENSE)
[![Stars](https://img.shields.io/github/stars/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/stargazers)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)](#环境要求)
[![Last commit](https://img.shields.io/github/last-commit/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/commits/main)


**当前版本：8.3.0（versionCode 830）** · Android 6.0+ · 已 Root 设备 · 指挥舱界面 + 自动化 + AI 管家

[下载最新 APK 与源码包（Releases）](https://github.com/guoweitong87-ship-it/netproxy/releases/latest)

> 给已 Root 的 Android 手机使用的 **NetProxy 控制中心**。把代理开关、游戏模式、节点切换、后台守护、日志、主题与 AI 管家收进一个 App；不需要 DSH Go 也能独立运行。
>
> ⚠️ 使用前务必阅读 [DISCLAIMER.md](DISCLAIMER.md)（免责声明 ）。本应用禁止商用；一切要钱卖软件的都是骗子。


### 8.x 最新能力
- **AI 管家升级成智能体**：原生 tools 函数调用 + 最多 6 轮「观察 → 判断 → 行动」，动作结果会回传给模型继续分析；先查证再下药（诊断、日志、延迟、节点画像、隐私体检、连接看板可组合调用），不再一律「重启 / 全面优化」。
- **进度卡**：等待时显示「处理中 Ns · 预计还要 ~Ns」，逐行列出模型的中间判断、正在执行的动作和每步结果。
- **隐私泄漏体检加强**：出口 IP 多源回退并带城市/ISP；节点地区与出口国家对照；系统是否被 VPN 接管、系统 DNS 服务器；IPv6 专用接口检测并对照归属；系统 DNS 解析与 Cloudflare DoH 结果对照；顶部给出结论与需注意项。
- **主题系统重做**：日间/夜间两套色盘 + 跟随系统；五档强调色（青 / 紫 / 粉 / 绿 / 橙）全部走主题属性，切换全局生效；选色窗带色点与勾选。
- **角色卡与社区爱称**：十张 AI 娘角色卡（大肥鱼、白龙娘、克大小姐、哈基米、千问大小姐、清言娘、月之暗面娘、海螺少女、阶跃娘、小G娘），默认跟随管家模型自动切换，也可在「外观与主题 → 角色卡」手动指定；首页副标题、聊天标题与顶部标签随之换爱称；Q 版圆头像同步切换。
- **结果条**：更多功能页的执行结果显示在底部固定条，可「放大」看全文、可关闭。
- **界面**：编辑排版风，导航移到顶部；聊天气泡使用独立底色与描边；选中标签加粗并带下划线；全局按压缩放反馈与入场动画。
- **自动驾驶**：App 内刷新时检查；另有常驻 `netproxy-autopilot.sh`（安装后台组件后生效，每 30 秒查一次，核心不在 ready 即重启，日志见 `/data/adb/netproxy-autopilot.log`）。

> 宣传文案见 [docs/PROMO.md](docs/PROMO.md)。

## 功能概览

### 控制与网络
- **代理开关**：开启 / 关闭 NetProxy 服务；关闭时写入暂停标志，守护不会擅自拉起；AI 也可操作（受权限开关控制）。
- **一键最优配置**：安全配置修复 → 清暂停 → 必要时启动 NetProxy → Proxy=Auto → 从 Auto 实测延迟中挑最快节点设为 Speed → 清游戏锁定 → 拉起守护。不重置 DNS / IPv6 / 分流规则。
- **配置修复**：检查修正 `auto_start`、Auto 组 block、伪节点 exclude、测速参数、Play 分流包名；报告 DNS/IPv6 状态；写入前备份 `.bak`。
- **节点面板**：读取 Auto 组节点与延迟，点选设为 **Speed** 或 **Proxy** 节点，支持刷新；首页与更多功能共用同一面板。
- **原生控制核心**：直连本机 NetProxy `/api/v1`（9090）与 Clash API（9092，端口从配置读取），读取服务状态、Proxy / Auto / Speed 策略组、节点延迟。

### 游戏模式与自动化
- **自动识别游戏**：按系统 `CATEGORY_GAME` 识别；进入游戏固定低延迟节点，大流量下载时切到最快 Speed 节点，下载完切回 Auto。可关闭，只认手动游戏列表。
- **自动选择最快节点**：从 Auto 的 `url_test_delay` 选最快节点；可关闭，改为在 NetProxy 里手动选。
- **游戏列表**：输入包名或从已安装的非系统应用中「选择」——支持搜索、全部/仅游戏切换、多选勾选后底部统一确认添加；可移除。
- **后台守护**：`netproxy-guard.sh` 检测服务并自愈重启；`game-auto.sh` 负责前台识别与自动游戏模式；另有条件自动切换（WiFi/蜂窝、夜间时段、低电量）、分应用直连。
- **条件规则 / 定时任务**：更多功能里编辑；AI 可设置「23 点关代理」这类定时；保存后守护每 30 秒检查。
- **延迟历史**：记录节点测速；连续变慢的节点会在选点时被避开。

### AI 管家（大肥鱼 / 鲸鱼娘）
- **智能体循环**：先读状态和实时快检，再按需调用诊断、日志、延迟、节点画像、隐私体检、连接看板、评分、网络副驾等只读动作，结合结果决定下一步；最多 5 轮，同一动作不会重复。回复可带 `|` 动作链一次做多步。
- **按病因下药**：服务没 ready → 重启/自修复；暂停中 → 清暂停；节点慢 → 切更快节点；配置异常 → 配置修复；连不上/解析失败 → 诊断、隐私、VPN 后再定；用户明确要才用「一键最优」。
- **可执行动作**：开关代理/游戏模式、切 Speed/Proxy 节点、列节点、重启服务、清暂停、自修复、配置修复、一键最优、回滚、增删游戏、导入导出、自动识别/自动选点、条件规则、直连、清定时/延迟、开发者模式、检查更新、记住偏好、设定时、隐私/体检/画像/连接。
- **三级权限开关**（模型设置内）：网络开关（默认开）、规则与列表（默认关）、高级操作（默认关）；越权会被拒并提示去开启。
- **模型配置**：DeepSeek 与任意 OpenAI 兼容接口；Key 只存本机；可从 `/models` 选模型；英文界面要求模型用英文回答。
- **进度与日志**：等待气泡显示当前步骤、动作和预计剩余时间；对话与动作回执按当前语言保存；最近 80 条保存本机，发模型带最近 12 条上下文。

### 界面与体验
- **顶部标签导航**：首页 / 更多 / 管家 / 日志四页，跟手拖动、松手吸附；选中项加粗带下划线。
- **主题系统**：自动 / 白天 / 夜间 + 五档强调色（青 / 紫 / 粉 / 绿 / 橙），全部走 `accentColor` 主题属性，切换后全局即时生效。
- **角色卡**：十张 AI 娘角色卡，默认按管家模型自动选，可手动指定；首页立绘、聊天头像、Q 版头像与社区爱称同步变化。
- **对话体验**：AI 气泡独立浅色/深色底与描边，用户气泡为强调色；执行进度卡可见步骤与预计耗时。
- **中英双语**：界面、按钮、弹窗、动态回执与发布页说明均中英同步；构建前有 i18n 审计门禁，新增中文文案未配英文会直接编译失败。
- **全面屏适配**：刘海安全区、系统栏图标随日夜深浅、宽屏（≥600dp）内容居中、手势条避让。
- **更多功能**：外观与主题、角色卡、节点面板、更新日志、权限管理、AI 记忆、内核版本、检查更新、条件规则、分应用直连、延迟历史、游戏列表导入导出、导出/导入设置、回滚/对比、状态缓存、开发者模式（改配置/规则，改前 `.bak` 与事务快照）。

### 系统集成
- 桌面小组件（鲸鱼代理）、快捷设置磁贴（代理开关 / 游戏模式）、通知（守护掉线 / 内核更新 / 后台组件更新）。
- 首次启动权限检查：通知（Android 13+）、root、应用列表；「更多功能 → 权限管理」可随时查看并重新申请。

### 版本与更新提醒
- **内核版本更新提醒**：读取本机内核版本（API → Clash `/version` → root 探测 sing-box），与 GitHub 最新 release 做 semver 比较；有新版首页横幅 + 通知；每 12 小时最多检查一次。
- **后台组件更新提醒**：App 内置脚本版本与已装 `scriptVersion` 比较，有新版首页横幅 + 通知。
- 首页底部显示：**软件 vX · 后台组件 vY · 内核 Z**。
- 「更多功能 → 检查更新」可查 App 的 GitHub Releases 更新。

## 环境要求

| 项目 | 要求 |
| --- | --- |
| Android | 6.0+（minSdk 23，targetSdk 36）；运行覆盖 Android 6–17 |
| Root | Magisk / KernelSU / SukiSU / APatch 等任选；探测 `/data/adb/ksu/bin/su` 等路径 |
| NetProxy | 已安装并运行；App 用 root 读 `/data/adb/netproxy/config/netproxy.json` 的 `api.secret` 和端口 |
| AI 管家（可选） | 一个 OpenAI 兼容接口 + API Key |
| 存储 | 导出文件写到 `/sdcard/Download/FeiyuNetProxy/`（不再使用 DSH-Go 目录） |

## 安装与首次使用

1. 安装 APK：老用户按签名选择 `FeiyuNetProxy-3.2.3.apk`（正常签名）或 `-oldkey.apk`（1.0/oldkey 旧签名用户）。
2. 首次启动按提示完成权限检查（通知 / root / 应用列表）。
3. 点「安装 / 更新后台组件」写入 `/data/adb` 并启动守护（临时 root 重启后需重新授权并再次启动）。
4. 正常使用；新版本装完后请再点一次「安装 / 更新后台组件」，让 `assets/` 里的脚本更新。

## 构建

无 Gradle，可复现构建（需要 Android platform-35 jar、platform-23 jar、build-tools）：

```bash
cd /root/workspace/netproxy-app
export ANDROID_JAR=/root/workspace/android/platform/android-35/android.jar
export PLATFORM23_JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
export BUILD_TOOLS=/root/workspace/android/build-tools/android-15
export OLD_KEYSTORE=feiyu-debug.keystore
./build.sh
```

产物：`build/FeiyuNetProxy-<version>.apk` 与 `build/FeiyuNetProxy-<version>-oldkey.apk`。

## 技术架构与目录

```text
src/com/feiyu/netproxy/
  MainActivity.java    单 Activity 宿主：Pager + 首页逻辑；MainPage 逻辑也在其中
  PagerLayout.java     手写 ViewPager：跟手滚动、吸附、惯性、页面宽度限制
  NavBar.java          底部导航绑定（Pager 高亮联动）
  MorePage.java        更多功能页（外观主题、节点、更新日志、导入导出、回滚、开发者）
  ChatPage.java        AI 管家页（对话、动作执行、权限门控）
  LogPage.java         日志页
  NodePanel.java       节点面板（首页 / 更多共用）
  ThemeManager.java    日夜模式与主题色（attachBaseContext + ThemeAccent_* overlay）
  FeiyuDialog.java     统一弹窗样式（带缩放淡入）
  I18n.java            中英文字符串表与动态前缀翻译
  NetProxyCore.java    本机 API 客户端（服务、策略组、节点、内核版本）
  Extras.java          状态缓存、规则、定时、延迟、导入导出、内核/脚本更新检查
  Prefs.java           设置读写（AI 权限开关等）
  Perms.java           通知/root/应用列表权限检查
  AiManager.java       OpenAI 兼容接口调用
  WhaleWidgetProvider / GameModeTileService / ProxyTileService  桌面小组件与磁贴
  RootShell.java       执行 root 命令
res/
  values/colors.xml    白天色板      values-night/colors.xml  夜间色板
  values/styles.xml    主题与样式    layout/*                 四个页面 + 弹窗元素
  drawable/            背景、按钮、卡片、主题立绘（夜间夜间单独 drawable-night）
  mipmap-*/            各密度应用图标
assets/               守护/安装脚本、署名许可
build.sh              无 Gradle 构建脚本
```

## 数据与文件位置

- 导出设置：`/sdcard/Download/FeiyuNetProxy/netproxy-settings.json`
- 导出游戏列表：`/sdcard/Download/FeiyuNetProxy/game-list.txt`
- 代理暂停标志：`/data/adb/proxy-paused` 与 `/sdcard/Download/FeiyuNetProxy/proxy-paused`
- 游戏列表：`/data/adb/game-mode-games.txt`
- 日志：`/data/adb/game-auto.log`、`/data/adb/netproxy-guard.log`、`/data/adb/netproxy-app.log`
- 后台脚本：`/data/adb/netproxy-guard.sh`、`game-auto.sh`、`game-mode.sh`、`proxy-switch.sh` 等
- AI 对话与偏好：App 私有目录与 SharedPreferences；Key 仅存本机

## 权限说明

| 权限 | 用途 |
| --- | --- |
| 通知 | 守护掉线、内核更新、后台组件更新提醒（Android 13+ 运行时申请） |
| root（su） | 读 NetProxy 配置、调用本机 API、写守护脚本与游戏列表、内核版本探测 |
| QUERY_ALL_PACKAGES | 列出非系统应用供手动多选添加游戏 |
| INTERNET / ACCESS_NETWORK_STATE | 访问本机 API、检查更新、AI 接口 |
| BATTERY_STATS | 条件自动切换读取电量 |

## 已知限制与未验证项

- 真机验证尚不完整：UI 渲染、不同 ROM 的前台识别、通知与后台保活、各版本 NetProxy API schema 均需逐机测试。
- 内核/后台组件版本比较基于 GitHub 最新 release 与 App 内脚本版本；网络不可用时显示未知，不会误报。
- 节点面板依赖 NetProxy API 可用；不可用时提示读不到节点列表。
- 主题色只影响强调色（`accentColor` attr），不改图片素材。
- AI 管家的判断质量取决于所配模型；动作仍受三级权限开关约束。
- 隐私/DNS 检测基于公共探针与系统解析对比，启用分流规则时「出口与节点地区不一致」不一定是泄漏。
- 常驻自动驾驶脚本需要先点一次「安装 / 更新后台组件」。

## 图片署名与许可

- 角色形象：「溟月」原型 上善无形；女仆鲸鱼娘 二次设计 ZipZipPipe；社区整理 TreapGoGo / bloodarea 等（详见 `assets/WHALE_GIRL_ATTRIBUTION.md`、`assets/WHALE_GIRL_LICENSE.md`）。
- 图集来源：`github.com/Iphsiibl/deepseek-whale-girl-gallery`（CC BY-NC-SA 4.0，各图版权归作者）；壁纸 `dsh-whale-girl-wallpaper`（MIT）。
- 应用内 Q 版头像与图标取自社区图集三视图；AI 娘角色卡与 Q 版图来自 aigengtu.com（梗鲸）角色百科，版权归原作者；禁止商用，不得冒充官方。
- 代码：MIT License（见 `LICENSE`）。

## 更新日志

完整历史见 [CHANGELOG.md](CHANGELOG.md)；App 内「更多功能 → 更新日志」列出近期变更。当前 8.0.0 主要更新：AI 管家多轮智能体与进度卡、隐私泄漏体检加强、主题系统五档强调色、角色卡与社区爱称/Q 版头像、结果条放大与关闭、中英文案门禁。

## 免责声明（摘要）

本项目与 DeepSeek、NetProxy 官方无关；按「现状」提供、无任何担保；需要 Root 且可能改动系统配置，风险自担；请遵守所在地法律法规与平台条款；大量代码由 AI 辅助生成，尚未完整真机验证。详见 [DISCLAIMER.md](DISCLAIMER.md)。
