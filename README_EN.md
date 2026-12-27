# FeiyuNetProxy (鲸鱼代理)

[简体中文](README.md) | **English**

[![Release](https://img.shields.io/github/v/release/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/releases/latest)
[![License](https://img.shields.io/github/license/guoweitong87-ship-it/netproxy?color=00b4d8)](LICENSE)
[![Stars](https://img.shields.io/github/stars/guoweitong87-ship-it/netproxy?color=00b4d8)](https://github.com/guoweitong87-ship-it/netproxy/stargazers)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)](#requirements)

**Current version: 6.2.0 (versionCode 620)** · Android 6.0+ (API 23–37) · Rooted devices

> A control center for **NetProxy** on rooted Android phones: proxy toggles, game mode, node switching, background guard, logs, themes and an AI butler — all in one app, without needing DSH Go.
>
> ⚠️ Read [DISCLAIMER_EN.md](DISCLAIMER_EN.md) before use. No commercial use; anyone charging money for this software is a scammer.

[Download latest APK and source zip (Releases)](https://github.com/guoweitong87-ship-it/netproxy/releases/latest)


### What's new in 6.x
- **Command-deck hero**: 288dp card with an orb and three rings behind the whale girl.
- **Command deck**: type one line on the home screen to run locally (proxy on/off, game mode, switch node, diagnose, probe, weekly report, drill, node profile, connections, rollback, optimal) without an AI key.
- **Autopilot**: when on, a status refresh restarts NetProxy if it is not ready (and not manually paused).
- **New features**: network copilot, experience score & weekly report, event automation (Wi-Fi SSID / foreground app / DNS failures / dryrun), diagnosis, LAN web console (random token), config share code (FY1. checksum), config transaction snapshots, fire drill (health-check / live injection), privacy leak check, VPN channel conflict, node profile, connections board, WebDAV sync.
- **All screens rebuilt**: home, more, chat, logs rewritten; bottom nav is a floating dock.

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
- **Deep integration**: reads live state and can toggle proxy/game mode, switch Speed/Proxy nodes, add/remove games, list nodes, export/import settings, toggle developer mode, self-repair, one-tap optimize, config repair, rollback, check updates, remember preferences and set schedules.
- **Three permission switches** (model settings): Network (on by default: proxy/game/nodes/games), Rules & lists (off: auto toggles, rules, schedules), Advanced (off: full rules, direct apps, import/export, developer mode, update check).
- **Model config**: DeepSeek or any OpenAI-compatible endpoint; Key stays on-device; model picker from `/models`.
- **Chat history**: last 80 messages kept locally; 12 sent as context when chatting; clearable.
- **Logs & repair**: forward filtered logs to the butler; default self-repair; errors (insufficient balance, bad key, rate limit, unreachable) get friendly hints.

### UI & experience
- **Single Activity + custom PagerLayout**: Home / More / Dafeiyu / Logs with follow-finger drag, snap and inertia; nav highlight, entrance animations, dialog scale/fade.
- **Themes**: Auto / Light / Dark + four accent colours (cyan / purple / pink / green) under More → Appearance & theme.
- **Character card**: whale-girl artwork blended into gradient + radial glow (light/dark variants); numbered status grid 01–05; chibi avatar in header, bubbles and bottom nav.
- **App icon**: custom badge — deep-sea gradient, neon ring with nodes, wave arcs and chibi whale girl.
- **Edge-to-edge**: safe insets for cutouts and system bars, transparent bars with light/dark icons, wide-screen (≥600dp) content narrowed and centred.
- **Bilingual**: Chinese / English switch; UI, dialogs, dynamic receipts and the butler follow the language.
- **More**: theme, node panel, changelog (bundled from `CHANGELOG.md`), permissions, AI memory, kernel version, check updates, asset downloads, about, conditional rules, per-app direct, delay history, game list/settings export & import, rollback/diff, state cache, developer mode (edit configs/rules, `.bak` first).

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

## Artwork credits & licenses

- Character: concept 上善无形; maid whale-girl redesign ZipZipPipe; community assembly TreapGoGo / bloodarea etc. See `assets/WHALE_GIRL_ATTRIBUTION.md` and `assets/WHALE_GIRL_LICENSE.md`.
- Gallery: `github.com/Iphsiibl/deepseek-whale-girl-gallery` (CC BY-NC-SA 4.0, each artwork belongs to its author); wallpapers `dsh-whale-girl-wallpaper` (MIT).
- Code: MIT License (see `LICENSE`). Markdown and UI text: freely reusable with attribution.

## Changelog

Full history: [CHANGELOG.md](CHANGELOG.md) · concise English: [CHANGELOG_EN.md](CHANGELOG_EN.md). In-app: More → Changelog (bundled from `CHANGELOG.md`).

## Disclaimer (summary)

Not affiliated with DeepSeek or NetProxy. Provided "as is" without warranty. Requires root and modifies system configuration — use at your own risk. Follow local laws and platform terms. Much code was AI-assisted and has not been fully verified on real devices. See [DISCLAIMER_EN.md](DISCLAIMER_EN.md).
