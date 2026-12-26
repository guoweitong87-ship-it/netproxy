# Changelog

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
- 
## 4.10 — persistent switches
- Store logging / auto-detect / auto-node switches immediately in app-private SharedPreferences; mirror to root files for daemons.
- Read UI state from preferences instead of re-reading root files on every refresh; migrate old root-file values once.
- Root grant syncs preferences to daemons; no settings reset after closing the log page or the app.

## 4.9 — log viewer manual refresh
- Remove 3-second auto refresh; logs update only on open, tab switch, or pressing 刷新.
- Remove text selection/focus from log view so Android cannot move the scroll position on text changes.

## 4.8 — log viewer scroll
- Stop auto-scrolling on the 3 s live refresh; scroll to the end only on first load / source tab switch.
- Bump version to 4.8; no daemon script changes.

## 4.7 — log viewer
- Add in-app log viewer with source tabs, search, error-only filter, 3 s live refresh, copy/share/clear and log switch.
- Add 256 KB / 800-line rotation to game-auto.log and netproxy-guard.log.
- Log root reads/writes moved off the UI thread.

## 4.6 — logging switch & tips
- Add「保存运行日志」switch; background daemons honor `/data/adb/netproxy.logging` and skip writing logs when off.
- Add「使用提示」card with first-run, manual list, auto-node, quick-entry, logging and AI hints.
- Existing install remains valid except scripts need one backend component update.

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
- New deep-sea gradient, full-width hero, glass cards, new typography, button gradients, entrance/pulse animations.

## 4.1 — auto network
- Automatically pick the fastest Speed node from measured `url_test_delay`; refresh periodically and on download.
- Game auto download/latency switching; Auto URLTest for low latency; guard self-healing.

## 4.0 — AI butler
- Whale-girl chat screen; reads status; executes proxy and game-mode actions through native core.
- OpenAI-compatible endpoint, model and key stored locally.

## 3.x — system integration
- Quick Settings tiles for proxy and game mode; home widget; foreground auto refresh; hero float animation.

## 2.x — native control
- Native NetProxy API control core direct from the app; local cleartext HTTP allowance; no shell round-trips for status/toggles.

## 1.11 — picker and reliability
- Installed-app picker; root command timeout; resume refresh; version label.

## 1.10 — new icon
- Pure geometric whale-tail logo icon.

## 1.x — early versions
- Standalone APK; install/update backend components; proxy and game controls; manual game list; whale-girl hero; root scripts.
