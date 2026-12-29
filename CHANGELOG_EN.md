# Changelog (English, recent versions)

Full Chinese history: [CHANGELOG.md](CHANGELOG.md)

## 6.9.0 — Bubble contrast, selected state and layout details
- Chat bubbles no longer share the page background: AI bubbles are white cards (dark gray at night) with a hairline border, 18dp radius and a light shadow; user bubbles are orange-red rounded blocks.
- The selected top tab is bold with a 2dp underline indicator.
- The home "Recent output" text gets a tinted box for readability.

## 8.6.0 — Network info, diagnostics export, expert-check shortcut
- New network_info tool/action: active link (WiFi/cellular/VPN/Ethernet), system DNS, domains, MTU, NetProxy state.
- New export_diag tool/action: writes app version, kernel version, network info, diagnosis, privacy check, VPN check, delay history and tails of three logs to Download/FeiyuNetProxy/diagnosis-<time>.txt.
- Chat quick chips gain "Expert check" to run the expert report in one tap.

## 8.5.0 — One-tap kernel update and no more false kernel alerts
- Kernel dialog adds "One-tap kernel update": after confirmation it downloads the latest NetProxy module zip (with its sing-box kernel) to Download/FeiyuNetProxy and installs it via Magisk (magisk --install-module) or KernelSU (ksud module install), then tells you to reboot; if no manager is found it tells you to install manually.
- reF1nd kernels are no longer compared against upstream SagerNet/sing-box tags (which wrongly reported 1.15.0-beta.6-reF1nd.1 as behind v1.15.0-beta.7); it now reads NetProxy's changelog version and kernel. Current 9.2.5 carries beta.6-reF1nd.1 and is up to date.

## 8.4.1 — Fix "null" spam in streamed replies
- In SSE streams a JSON null `content` was turned into the literal string "null" and appended over and over; content, reasoning_content and tool_call id/name/arguments are now guarded with isNull, as is non-streamed content.

## 8.4.0 — Expert network butler and multimodal images
- New expert tools: ping_host (loss/latency), dns_lookup (system resolution vs Cloudflare DoH), http_probe (URL status & timing), rules_show (conditional rules), expert_report (diagnosis + privacy check + VPN conflict).
- System prompt adds a layered troubleshooting method: link/loss → DNS → proxy/rules/nodes → privacy & system conflicts; evidence and conclusion first, minimal effective action, re-verify after fixing.
- Chat input row gets an "Img" button: pick from gallery, downscale to ≤1024px JPEG 85%, send with the message as image_url to a multimodal model; failures show a toast; English strings included.
- Tool/action chains also accept ping:host, dns:domain, http_probe:url, rules_show, expert_report.

## 8.3.0 — Streaming butler output
- Native tool-calling rounds now use SSE streaming (stream=true); generated text appears live in the progress card on a "writing: …" line, refreshed every 250 ms.
- Streams aggregate content and tool_calls (id/name/arguments by index) while keeping the 6-round agent loop; endpoints rejecting tools or streaming still fall back to the JSON protocol.

## 8.2.0 — Native tool calling and post-fix verification for the butler
- Butler requests now send OpenAI-compatible `tools`: the model can call net_status, net_diagnose, read_logs, node_delays, probe_nodes, score_nodes, node_profile, connections_board, privacy_check, vpn_check, network_drill, restart_service, self_repair, config_repair, optimize, rollback, clear_pause, proxy_on/off, game_on/off, list_nodes, set_speed, set_proxy, run_action, remember, schedule directly.
- Endpoints that reject tools (400/unsupported) automatically fall back to the JSON text protocol; native tool_calls get observations back via tool_call_id and continue the loop.
- Context window now carries the last 24 messages (was 12); prompt asks the model to re-check status/diagnose after repair actions and switch plans if still broken.

## 8.1.2 — Butler model capability handling for strong models
- Output cap 2048→4096 tokens, read timeout 90s→120s, agent loop up to 6 rounds; normal models use temperature 0.4.
- When a reasoning model returns only reasoning_content and empty content, the thinking text is no longer used as the answer; it errors clearly so you can retry or switch models. Any OpenAI-style model name works (gpt6.3a, cl5.6, df4.1f1214 etc.).
- The abbreviated-name matching added in 8.1.1 only drives character-card auto-switch, not model capability.

## 8.1.1 — Recognize abbreviated model names (gpt6.3a / cl5.6 / df4.1f1214 etc.)
- Automatic character-card matching now understands more naming styles: gpt* → White Dragon; cl*, claude, sonnet, opus, haiku → Claude-sama; df*, ds*, deepseek, r1 → Dafeiyu; gem*/gemini → Hakimi; qw*/qwen/tongyi → Qwen lady; glm*/zhipu → Qingyan; kimi/moonshot → Moonshot; mm*/minimax/abab → Conch girl; step* → Stepfun; grok/xai → Little G.

## 8.1.0 — Butler model handling and the "……" fix
- Fixed repeated "……" replies: non-JSON model output was swallowed before; plain text is now used as the reply, and JSON wrapped in fences or surrounded by prose is still parsed.
- Default model is now deepseek-reasoner for fresh installs; normal models use temperature 0.4, max_tokens 2048, 90 s timeout; reasoning models get no temperature and reasoning_content is accepted when content is empty.
- Empty or punctuation-only replies trigger one automatic retry, then a clear follow-up question; prompt now forbids bare ellipsis / playing dead and limits clarifying questions to one key point.
- Model quality depends on the endpoint and key configured in butler settings; any OpenAI-compatible large model works.

## 8.0.0 — Privacy leak check expanded
- Exit IP with multiple fallbacks (ipify / ipwho.is / ipinfo / ip-api / ifconfig.me), plus city and ISP; exit country still resolves when ipinfo is blocked.
- New node-region comparison: warns when the exit country differs from the chosen node region (another exit or split routing).
- Shows whether the system network is captured by a VPN and the system DNS servers; warns when NetProxy is ready without a VPN transport.
- IPv6 tested via v6-only endpoints; when reachable, its country is compared with the IPv4 exit to tell proper capture from a direct leak.
- DNS test compares system resolution with Cloudflare DoH to detect local DNS rewriting; a verdict line now leads with no obvious anomaly or N issues.

## 7.9.0 — Visible butler progress: thoughts, actions and ETA
- The waiting bubble becomes a live progress card: "working N s · ~N s left", with lines "Think: …", "Do: action" and "✓ result summary", refreshed every second.
- ETA is computed from this turn's model latency and average completed action time, capped at 20 s; the card is removed when done, leaving the final reply and receipts.

## 7.8.0 — Butler upgraded to a perceive-decide-act agent
- Each question now runs an agent loop of up to 5 rounds: model proposes an action, the app executes it, the observation is fed back to the model, and it decides the next step until action=none; duplicate actions are blocked, and the thinking bubble shows (1/5) progress.
- New agent rules in the system prompt: clarify the goal, gather evidence before acting, say so or ask when evidence is thin, never make things up; one action per round, then a final answer stating the diagnosis, what was done and next step.

## 7.7.0 — Butler checks before it treats
- Rewritten prompt: gather evidence first (status/diagnose/logs/delays/profile/probe/score/connections/privacy/vpn/drill read-only checks), then pick 1–2 targeted actions based on the cause; no default optimize/self_repair; no action during small talk.
- One reply can chain multiple actions with | (up to 4), e.g. diagnose|restart_service or logs|delays|set_speed:node, executed in order with results shown.
- Live quick-diagnosis summary (Brain.diagnose) is fed to the model each turn; new actions drill, probe, score, copilot.

## 7.6.2 — English fixes
- Action receipts in chat history are now stored and shown in the current language; English UI no longer mixes Chinese (full optimize / config repair output phrases translated).
- Stronger English-only instruction for the butler in English mode.
- Home title shrinks to 28sp in English so FeiyuNetProxy no longer wraps mid-word; character nicknames in subtitle and chat title are translated too (Claude-sama / Hakimi).

## 7.6.1 — Two nicknames renamed
- Gemini's nickname is now "哈基米" (Hakimi) and Claude's is "克大小姐" (Claude-sama); home subtitle, chat title and nav tab follow.

## 7.6.0 — Text follows the character card with community nicknames
- Home subtitle, the bottom "Dafeiyu" tab and the chat "Dafeiyu · Butler" title now use the current card's community nickname: Dafeiyu (Whale girl) / White Dragon (GPT) / Claude-chan / Gemini twins / Qwen lady / Qingyan (GLM) / Moonshot (Kimi) / Conch girl (MiniMax) / Stepfun / Little G (Grok).
- Nicknames come from the aigengtu.com character wiki; switching the card manually or changing the butler model updates titles and tabs; English UI shows English names.

## 7.5.1 — Removed duplicate night character image
- The night character image is identical to the day one; removed the duplicate drawable-night copy, shrinking the APK by ~0.9 MB without recompressing or lowering image quality.

## 7.5.0 — Q-version avatars from the site's own Q art
- Cropped round Q avatars for seven characters (Claude, Gemini, GLM, GPT, Grok, Kimi, Qwen) from the Q-version turnaround sheets on aigengtu.com; DeepSeek from the Halloween Q group illustration. MiniMax and StepFun have no Q art on the site, so their card-cropped avatars stay.
- Avatar switching still follows the character-card setting (auto by model / manual).

## 7.4.0 — Chibi avatars as WebP, smaller release
- Chibi avatars now stored as WebP (~20 KB each instead of ~130 KB), bringing the APK from 7.8 MB down to 7.0 MB to avoid upload timeouts.

## 7.3.0 — Chibi butler avatars
- A round chibi avatar for each of the ten AI girls (cropped from the matching character card head, circular mask), stored as drawable-nodpi/avatar_char_*.png.
- Chat header avatar and AI bubble avatar follow the same character-card choice: auto by butler model, or the manually picked card; the whale girl keeps the original avatar.

## 7.2.0 — Character card pack: auto by model + manual switch
- Added the ten AI-girl character cards (Claude / DeepSeek / Gemini / GLM / GPT / Grok / Kimi / MiniMax / Qwen / StepFun), upscaled to 1280 px wide and sharpened.
- Cards follow the butler model automatically by default (deepseek / gpt / claude / gemini / qwen / glm / kimi / minimax / step / grok; unknown falls back to the whale girl).
- New "Character card" section in Appearance & theme: follow model / whale girl / ten cards, manual pick applies immediately; home illustration and chat avatar follow.

## 7.1.0 — Amber theme fix and character background cleanup
- Fixed picking "amber" still showing cyan: ThemeManager.apply was missing the amber branch; now wired to ThemeAccent_Amber.
- Re-cut the character art background: after clearing the connected background, white pockets between hair strands and inside the arm are removed too (apron kept); both day and night images updated.

## 7.0.0 — Theme system overhaul
- Fixed "cyan" showing orange: default cyan is now real cyan (#0891B2 day, #22D3EE night); orange is a separate preset.
- All screens, buttons, selected states, tab underline, chat bubbles, dialogs, switches and node panel now use the accentColor theme attribute, so switching accents updates everything.
- Rebuilt the theme dialog: display mode (auto / day / night) plus five accents (cyan / purple / pink / green / amber) with color dots and a check mark on the current one.
- New ThemeAccent_Amber style and accentAmber color; no more hard-coded orange.

## 6.8.0 — Expandable and closable result bar, more English
- More-page bottom result bar: tap the text or Expand to open a scrollable full-text dialog with a close button; the × on the right hides the bar.
- More English: input hints (search logs, chat input, command example), copilot hint line, event automation key list, share-code export/import text, diagnosis findings/next step, paused/game values, full-width brackets and the "条" counter.
- Build gate: build.sh runs tools/i18n_audit.py --strict first; any new Chinese UI string without an English entry fails the build.

## 6.7.0 — English coverage (new features, dynamic output, release notes)
- English added for new-feature UI, dialogs and buttons: new experiments, snapshots, fire drill, privacy check, VPN conflict, WebDAV, share code, LAN console and more.
- Phrase-level English for dynamic Ops / Brain / NetProxyCore / Extras output: drill reports, live injection, score weekly report, copilot advice, node profile, connections board, clipboard/install/repair messages.
- LAN web console follows the app language (Chinese or English).
- GitHub release notes are now bilingual (Chinese section + English section).

## 6.6.0 — Persistent result bar + global motion
- More-page results no longer sit at the very bottom: a result bar is fixed above the bottom edge, so tapping any row shows "running…" then the result immediately, even with developer mode expanded.
- New Anim helper: buttons, rows and tabs press-scale to 0.96 and bounce back, chat bubbles and log refreshes fade up, the result bar slides in; all 90–280ms with deceleration easing.

## 6.5.0 — Autopilot is a real daemon; every config write snapshots first
- Autopilot no longer depends on UI refreshes: new netproxy-autopilot.sh daemon (checks /api/v1/service every 30 s, restarts when not ready and not manually paused, logs) started/stopped by the app switch; flag /data/adb/netproxy-autopilot.on, booted via service.d, installed with components.
- Config snapshots completed: rule edits, direct-app edits and manual netproxy.json / sing-box edits snapshot first too.

## 6.4.0 — Editorial layout: new skeleton, not just a recolor
- Navigation moved from bottom to top: four text tabs switch pages; bottom dock removed.
- Home hero is now a poster: 42sp title, numbered overline, character on the right, hairline rule.
- Black/white/gray base with orange-red accent (paper white by day, ink black at night); cards are transparent, sections divided by hairlines, square outlined buttons.
- Editorial type scale: small mono section titles, 38–42sp page titles, 15sp row titles.

## 6.3.0 — Material 3 tonal material
- Replaced the dark stroked glass look with tonal surfaces: cards, dock, dialogs and inputs have no strokes or gradients, only flat tone layers.
- Light theme: neutral light background + white cards + blue primary; dark theme: deep gray background + dark cards + bright blue primary (no more cyan/violet neon).
- Solid pill buttons (no gradient); larger radii (cards 28dp, tiles 20dp, rows/inputs 18dp, chips 20–26dp).
- Home hero dropped the orb and three rings for a flat tonal card.

## 6.2.0 — All screens rebuilt
- Home: command-deck hero, command deck, 2x2 status tiles, separate cards for game mode, proxy control, game list, backend components, recent output.
- More: ABYSS / SETTINGS header, grouped cards (Automation / Config & backup / System / New features / Developer).
- Chat: orb avatar, 20sp title, pill settings button, quick chips and input row.
- Logs: 24sp title, local-only pill, reorganized filters and action rows, card log area.
- Bottom nav: floating dock.

## 6.1.0 — Command deck and autopilot
- New Command deck card on the home: a local command bar that executes one-line commands (proxy on/off, game mode, switch node, diagnose, drill, probe, score report, node profile, connections, rollback, self-repair, optimal) with no AI key needed.
- New Autopilot switch: when on, a status refresh that finds NetProxy not ready (and not manually paused) restarts the service and re-reads state.

## 6.0.0 — Home hero redesign (Abyss Deck)
- The hero is now a command-deck layout: 296dp card, glow orb and two rings behind, larger whale girl on the right, title 34sp on the left, overline ABYSS DECK // NETPROXY.
- New vector drawables bg_orb / bg_ring / bg_ring_inner.

## 5.5.0 — Compatibility fixes and drill pid fallback
- Share code and WebDAV Base64 switched to android.util.Base64 (java.util.Base64 needs Android 8+ and would crash on Android 6–7 with minSdk 23).
- Live fault injection now reads the core pid from pid / worker_pid / core_pid / worker.pid, falling back to pgrep -f sing-box.

## 5.4.0 — Visual refresh: deep space blue + electric cyan/violet
- New light/dark palettes: deep space blue base, brighter cyan/violet accents, layered card surfaces and borders.
- Cards 22dp, rows/inputs 14dp, pill buttons 26dp, dialogs 24dp, hero 24dp.
- Typography and spacing tweaks; home title 30sp, 20dp outer padding.

## 5.3.0 — Guard core liveness check
- netproxy-guard.sh now checks /api/v1/service state first each loop; if not ready for 45 s it restarts the core (previously it only reacted when Baidu worked but IPv6 didn't, so a killed core could wait up to 3 minutes).
- Guard poll reduced from 60 s to 30 s; script version bumped to 7.1 so the app prompts to update components.

## 5.2.0 — Live fault injection and 5.x polish
- Fire drill in two modes: health-check (read-only) and live injection (kills the core, waits up to 55 s for the guard to recover, restarts manually if not, reports the result).
- Transaction snapshots kept to the latest 20 (older auto-pruned); One-tap optimal also snapshots first and includes the snapshot ID in the result.
- Privacy check adds exit country (ipinfo); AI butler gets privacy / vpn / profile / connections actions.
- English added for the 5.x rows, buttons and common result messages.

## 5.1.0 — Transaction snapshots, drill, privacy check, VPN conflict, node profile, WebDAV sync, connections board
- Config transaction snapshots: before repair, archive netproxy.json, sing-box config, auto rules and game list to /data/adb/netproxy-tx/<time>; restore by ID and restart NetProxy.
- Network fire drill (health-check style): checks NetProxy API, 204 probe, guard and rules daemon, script files and config presence.
- Privacy leak check: exit IP, IPv6 reachability, DNS comparison, flags IPv6 bypass risk.
- VPN channel conflict: counts VPN networks and tun interfaces to detect another VPN/accelerator taking the channel.
- Node profile: groups Auto nodes by region, flags fake (expired/traffic/official) nodes, lists fastest per region and top 5.
- WebDAV sync: upload/download rules, schedules, AI memory and game list; credentials stay on device.
- Connections board: active connections from Clash API, top 8 hosts by traffic.

## 5.0.0 — New: copilot, experience scores, event automation, diagnosis, LAN console, share code
- Network copilot: analyses success rate and latency per app/node, suggests node switches / avoiding bad nodes / a preferred node; applies Speed only after you confirm.
- Experience score & weekly report: samples every 5 minutes (or tap "Probe"), scores nodes 0–100 by success rate and latency, shows a 7-day ranking.
- Event automation: condition daemon now also triggers on a specific Wi-Fi SSID, a foreground app, and recent DNS failure count, plus dryrun=1 to log without acting.
- Diagnosis: one pass over service, exit, Auto/Speed, pause, root, script version and log errors, returns issue list + one-step fix; AI butler gets a diagnose action.
- LAN web console: a local web page with a random token; a browser on the same LAN can view state, toggle proxy/game mode, restart and self-repair; stops when the app closes.
- Config share code: packs rules, schedules, AI memory and game list into a FY1. code with a SHA-256 checksum verified on import.

## 4.3.1 — Atom fallback tag & English dialog title
- When GitHub API is rate-limited and the app falls back to releases.atom, take the version from the `/releases/tag/<tag>` link (URL-decoded) instead of the release title; fixes missing APK attachment rows and wrong up-to-date comparison.
- Add English strings for "Latest version" / "New version found".
- In-app changelog now switches to the English changelog when the UI language is English.

## 4.3.0 — English & layout fixes
- English: permission status lines, update-dialog titles/headings, better "up to date" wording, shorter log action labels.
- Logs page buttons moved to a 2×2 grid (Refresh/Copy, Share/Clear) so English labels no longer clip or wrap.
- Repository adds English README, disclaimer and changelog.

## 4.2.1 / 4.2.0 — Android 6–17 compatibility
- targetSdk 35/36, `android:exported`, predictive-back callback.
- Unified edge-to-edge insets (API 30+ WindowInsetsController, API 23–29 layout flags), transparent bars with day/night icons.

## 4.1.x — Butler persona, kernel fixes
- Warmer AI-butler persona (short, human-like, cool outside/warm inside, time-aware), random greetings.
- Kernel version display cleaned (`true` suffix removed); kernel check adds ETag cache and Atom fallback for 403/429.

## 4.0.x — Update experience & polish
- In-app update dialog: version comparison, scrollable release notes, APK + source-zip attachments downloaded via DownloadManager, copy link / open release page.
- About dialog, dynamic long-press shortcuts (Dafeiyu / Logs / Check updates), daily auto-backup (7 copies), node delay colours.
- Friendly AI error hints (balance, key, rate limit, offline); permission status English; bundled changelog from CHANGELOG.md.

## 3.1.x–3.2.x — UI refactor
- Single-Activity Pager with follow-finger drag, themes (Auto/Light/Dark + 4 accents), whale-girl character card, custom icon, edge-to-edge, animations.
- Home status line shows software / backend / kernel versions; More → AI memory dialog.
