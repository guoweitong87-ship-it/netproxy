# Changelog (English, recent versions)

Full Chinese history: [CHANGELOG.md](CHANGELOG.md)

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
