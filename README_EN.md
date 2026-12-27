# FeiyuNetProxy (鲸鱼代理)

[简体中文](README.md) | **English**

[![Release](https://img.shields.io/github/v/release/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/releases/latest)
[![License](https://img.shields.io/github/license/guoweitong87-ship-it/netproxy?color=00b4d8)](LICENSE)
[![Stars](https://img.shields.io/github/stars/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/stargazers)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)

**Current version: 8.2.0 (versionCode 820)** · Android 6.0+ (API 23–37) · Rooted devices

> A control center for **NetProxy** on rooted Android phones: proxy toggles, game mode, node switching, background guard, logs, themes and an AI butler — all in one app, without needing DSH Go.
>
> ⚠️ Read [DISCLAIMER_EN.md](DISCLAIMER_EN.md) before use. No commercial use; anyone charging money for this software is a scammer.

[Download latest APK and source zip (Releases)](https://github.com/guoweitong87-ship-it/netproxy/releases/latest)


### What's new in 8.x
- **Butler is an agent**: up to 5 observe → decide → act rounds per question; action results are fed back to the model. It gathers evidence first (diagnosis, logs, latency, node profile, privacy check, connections) and picks targeted actions instead of always restarting or running full optimization.
- **Progress card**: while waiting it shows "working N s · ~N s left", the model's interim judgment, the action being executed and each step's result.
- **Privacy leak check upgraded**: multi-source exit IP with city/ISP; node region vs exit country; VPN transport and system DNS servers; IPv6-specific probe with country comparison; system DNS resolution vs Cloudflare DoH; verdict and attention list at the top.
- **Theme system rebuilt**: light/dark/system modes plus five accents (cyan / purple / pink / green / amber) all driven by the accentColor theme attribute; picker with color dots and a check mark.
- **Character cards and community nicknames**: ten AI-girl cards (Dafeiyu, White Dragon, Claude-sama, Hakimi, Qwen lady, Qingyan, Moonshot, Conch girl, Stepfun, Little G); auto-selected from the butler model or picked manually under Appearance & theme → Character card; home subtitle, chat title and top tab follow the nickname, and chibi avatars switch together.
- **Result bar**: More-page output now sits in a bottom bar with Expand and Close.
- **UI**: editorial layout with top tabs; chat bubbles have their own fill and border; active tab is bold with an underline; press-scale feedback and entrance animations.
- **Autopilot**: besides the in-app refresh check, a resident `netproxy-autopilot.sh` daemon (after installing backend components) checks every 30 s and restarts the core when not ready; log at `/data/adb/netproxy-autopilot.log`.

> Promo copy: [docs/PROMO.md](docs/PROMO.md).

## Features

### Control & network
- **Proxy on/off**: writes a pause flag so the guard will not restart it; the AI butler can do the same (permission-gated).
- **One-tap optimal setup**: safe config repair → clear pause → start NetProxy if needed → Proxy=Auto → pick fastest node → set Speed → clear game lock → start guard. Does not reset DNS / IPv6 / routing rules.
- **Config repair**: fixes `auto_start`, Auto-group block entries, dummy-node excludes, test parameters, Google Play split packages; reports DNS/IPv6 status; backs up to `.bak` before writing.
- **Node panel**: reads Auto-group nodes and delays; tap a node to set it as **Speed** or **Proxy** node. Shared by Home and More. Delays are colour-coded (fast / medium / slow).
- **Native core**: talks directly to NetProxy `/api/v1` (9090) and the Clash API (9092, port read from config). Reads service state, Proxy/Auto/Speed selectors, delays and kernel version.

### Game mode & automation
- **Auto-detect games** by system `CATEGORY_GAME`; locks a low-latency node while in game, switches to the fastest Speed node during big downloads, then back to Auto.
- **Auto fastest node** from Auto's `url_test_delay`; can be turned off to select manually.
- **Game list**: add packages manually or pick installed non-system apps (search, All/Games filter, multi-select); remove anytime.
- **Background guard**: `netproxy-guard.sh` restarts the service on failure; `game-auto.sh` handles foreground detection and game mode; support for conditional rules (Wi-Fi/cellular, night hours, low battery), per-app direct routes and schedules.
- **Delay history**: records node latency; nodes that keep getting slower can be avoided.

### AI butler (Dafeiyu / whale girl)
- **Agent loop**: reads state and a live quick diagnosis, then calls read-only actions (diagnose, logs, delays, node profile, privacy, connections, score, copilot) and decides the next step from results; up to 5 rounds, no repeated action. One reply can chain actions with `|`.
- **Cause-based treatment**: service not ready → restart/self-repair; paused → clear pause; slow node → switch to faster; bad config → config repair; can't connect / DNS failures → diagnose, privacy, VPN first; "optimal" only when asked.
- **Actions**: proxy/game toggles, switch Speed/Proxy node, list nodes, restart service, clear pause, self-repair, config repair, optimize, rollback, add/remove games, export/import, auto-detect/auto-node toggles, conditional rules, direct apps, clear schedules/delays, developer mode, check update, remember, schedules, privacy/drill/profile/connections.
- **Three permission switches** (in model settings): Network (on by default), Rules & lists (off), Advanced (off); overreach is refused with a hint.
- **Model config**: DeepSeek or any OpenAI-compatible endpoint; key stays on device; model picker from `/models`; English UI asks the model to reply in English.
- **Progress & history**: waiting bubble shows step, action and ETA; replies and receipts are stored in the current language; last 80 messages kept locally, 12 sent as context.

### UI & experience
- **Top tab navigation**: Home / More / Butler / Logs, swipe between pages; active tab bold with underbar.
- **Theme**: System / Light / Dark + five accents (cyan / purple / pink / green / amber), all via the accentColor attribute, applied globally.
- **Character cards**: ten AI-girl cards, auto by butler model or manual; home illustration, chat avatar, chibi avatar and community nickname switch together.
- **Chat experience**: AI bubbles have their own light/dark fill and border, user bubbles use the accent; progress card shows steps and ETA.
- **Chinese & English**: UI, buttons, dialogs, dynamic receipts and release notes stay in sync; a build-time i18n audit fails the build when added Chinese text lacks an English entry.
- **Edge-to-edge**: notch insets, system bar icon contrast, content capped at 600dp on wide screens, gesture inset padding.
- **More features**: appearance & theme, character card, node panel, changelog, permissions, AI memory, kernel version, check updates, conditional rules, per-app direct, delay history, game list and settings export/import, rollback/diff, state cache, developer mode (edit configs/rules with `.bak` and transaction snapshot first).

### System integration
- Home-screen widget (FeiyuNetProxy), Quick Settings tiles (proxy / game mode), notifications (guard down / kernel update / script update).
- Long-press app shortcuts: Dafeiyu, Logs, Check updates.
- Auto update check once per 24h (notification, once per tag) and in-app release dialog with version diff, release notes, APK + source-zip attachments downloaded by DownloadManager.
- Daily auto backup of settings to `Download/FeiyuNetProxy/auto-backup/` (keeps 7).
- Version line on Home: **Software vX · Backend vY · Kernel Z**.
- Kernel update check: API → Clash `/version` → root probe; semver compare with GitHub latest; 12h interval.

## Requirements

| Item | Requirement |
| --- | --- |
| Android | 6.0+ (minSdk 23, targetSdk 36); runs on Android 6–17 |
| Root | Magisk / KernelSU / SukiSU / APatch; probes `/data/adb/ksu/bin/su` etc. |
| NetProxy | Installed and running; app reads `api.secret` and port from `/data/adb/netproxy/config/netproxy.json` via root |
| AI butler (optional) | An OpenAI-compatible API base URL + API Key |
| Storage | Exports go to `/sdcard/Download/FeiyuNetProxy/` |

## Install & first run

1. Install the APK: choose `FeiyuNetProxy-<version>.apk` (normal signature) or `-oldkey.apk` for older-signature installs.
2. Grant notification/root/app-list permissions from the prompt or More → Permissions.
3. Tap **Install / update components** to write scripts to `/data/adb` and start the guard.
4. After upgrading the app, tap **Install / update components** again to refresh scripts.

## Build

No Gradle required (needs platform-35 jar, platform-23 jar, build-tools, JDK):

```bash
cd netproxy-app
export ANDROID_JAR=/root/workspace/android/platform/android-35/android.jar
export PLATFORM23_JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
export BUILD_TOOLS=/root/workspace/android/build-tools/android-15
export OLD_KEYSTORE=feiyu-debug.keystore
./build.sh
```

Outputs: `build/FeiyuNetProxy-<version>.apk` and `build/FeiyuNetProxy-<version>-oldkey.apk`.

## Architecture

```text
src/com/feiyu/netproxy/
  MainActivity.java    Single-Activity host: pager + Home logic
  PagerLayout.java     Custom ViewPager (drag, snap, fling, width cap)
  NavBar.java          Bottom navigation binding
  MorePage.java        More page (theme, nodes, changelog, import/export, rollback, dev)
  ChatPage.java        AI butler (chat, action execution, permission gating)
  LogPage.java         Log viewer
  NodePanel.java       Node panel shared by Home and More
  ThemeManager.java    Light/dark + accent colour (overlay themes)
  FeiyuDialog.java     Unified dialog style with scale/fade
  I18n.java            Chinese/English string table and dynamic-prefix translation
  NetProxyCore.java    Local API client (state, selectors, nodes, kernel version)
  Extras.java          Cache, rules, schedules, delays, import/export, update checks
  Prefs.java           SharedPreferences helpers
  Perms.java           Notification/root/app-list permissions
  AiManager.java       OpenAI-compatible client
  WhaleWidgetProvider / GameModeTileService / ProxyTileService  Widget + tiles
  RootShell.java       Root command execution
res/
  values/colors.xml    Light palette   values-night/colors.xml  Dark palette
  values/styles.xml    Themes & styles layout/* four pages + dialog views
  drawable/            Backgrounds, buttons, cards, artwork (night in drawable-night)
  mipmap-*/            Launcher icons per density
assets/                Guard/install scripts, changelog.md, attribution & license
build.sh               Gradle-free build script (copies CHANGELOG.md into assets)
```

## Data locations

- Settings export: `/sdcard/Download/FeiyuNetProxy/netproxy-settings.json`
- Auto backups: `/sdcard/Download/FeiyuNetProxy/auto-backup/netproxy-settings-YYYYMMDD.json` (last 7)
- Game list export: `/sdcard/Download/FeiyuNetProxy/game-list.txt`
- Pause flags: `/data/adb/proxy-paused`, `/sdcard/Download/FeiyuNetProxy/proxy-paused`
- Game list: `/data/adb/game-mode-games.txt`
- Logs: `/data/adb/game-auto.log`, `/data/adb/netproxy-guard.log`, `/data/adb/netproxy-app.log`
- Guard scripts: `/data/adb/netproxy-guard.sh`, `game-auto.sh`, `game-mode.sh`, `proxy-switch.sh`
- AI chat/preferences: app-private storage and SharedPreferences; Key stays on-device

## Permissions

| Permission | Purpose |
| --- | --- |
| Notifications | Guard down / kernel update / script update alerts (runtime request on Android 13+) |
| root (su) | Read NetProxy config, call local API, write scripts & game list, kernel probe |
| QUERY_ALL_PACKAGES | List non-system apps for multi-select game adding |
| INTERNET / ACCESS_NETWORK_STATE | Local API, update checks, AI endpoint |
| BATTERY_STATS | Conditional rules reading battery level |

## Known limits & untested items

- Real-device verification is incomplete: UI rendering, OEM foreground detection, notifications/background survival and NetProxy API schema across versions still need device tests.
- Kernel/script update checks compare GitHub latest release and bundled script version; unavailable network shows unknown and does not raise false alerts.
- Node panel depends on NetProxy API; shows a message when unavailable.
- Accent colour only changes the `accentColor` attribute, not image assets.
- Butler quality depends on the configured model; actions remain gated by the three permission switches.
- Privacy/DNS checks compare public probes with system resolution; with split routing an exit/node-region mismatch is not necessarily a leak.
- The resident autopilot script is installed by tapping "Install / update components" once.

## Artwork credits & licenses

- Character: concept 上善无形; maid whale-girl redesign ZipZipPipe; community assembly TreapGoGo / bloodarea etc. See `assets/WHALE_GIRL_ATTRIBUTION.md` and `assets/WHALE_GIRL_LICENSE.md`.
- Gallery: `github.com/Iphsiibl/deepseek-whale-girl-gallery` (CC BY-NC-SA 4.0, each artwork belongs to its author); wallpapers `dsh-whale-girl-wallpaper` (MIT).
- Code: MIT License (see `LICENSE`). Markdown and UI text: freely reusable with attribution. AI-girl character cards and Q avatars come from aigengtu.com (梗鲸), copyright their authors; no commercial use, do not impersonate official.

## Changelog

Full history: [CHANGELOG.md](CHANGELOG.md) · concise English: [CHANGELOG_EN.md](CHANGELOG_EN.md). In-app: More → Changelog (bundled from `CHANGELOG.md`).

## Disclaimer (summary)

Not affiliated with DeepSeek or NetProxy. Provided "as is" without warranty. Requires root and modifies system configuration — use at your own risk. Follow local laws and platform terms. Much code was AI-assisted and has not been fully verified on real devices. See [DISCLAIMER_EN.md](DISCLAIMER_EN.md).
