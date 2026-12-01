# Privacy Policy - STORM WINDOS

Last updated: 2026-12-01

This Privacy Policy applies to **STORM WINDOS** (Android and Windows x64 editions, Android package `com.stormwindos.emulator`, repository `https://github.com/ReiKatari/STORM_WINDOS`).

---

## 1. General Overview

- **STORM WINDOS is 100% free and open-source software** without ads, subscriptions, analytics SDKs, crash trackers, or user telemetry servers.
- Emulation, game files, hard disk images, saves, save states, and hardware configurations stay strictly local on your device.

## 2. Local Data Storage

- **Android**: app internal storage (`filesDir` / `cacheDir`) and user-selected game folders (`/storage/emulated/0/STORM WINDOS/`).
- **Windows**: `%APPDATA%\STORM WINDOS\` (or portable directory alongside the executable).
- Passwords for optional **RetroAchievements** sign-in are transmitted over HTTPS only during login (`r=login2`) and are **never** saved locally; only username and session token are stored until sign-out or uninstall.

## 3. Optional Online Requests

Network traffic is initiated only when you use optional online features:

1. **STORM GAMES WORLD (`stormgamesworld.ru`)**: catalog metadata, regional game cover art, game/translation downloads, and STORM WINDOS app update checks.
2. **GitHub (`github.com` / `api.github.com`)**: app update mirror and optional custom Adreno/Mali Vulkan driver releases (including `bmdhacks/malisx2` and Mesa Turnip repositories).
3. **RetroAchievements (`retroachievements.org`)**: optional achievement/leaderboard sync and Rich Presence.
4. **Libretro Thumbnails (`cdn.jsdelivr.net` / `raw.githubusercontent.com`)**: optional MS-DOS and MSX/MSX2 boxart lookup.

## 4. Contact

For privacy or security questions, please open an issue at `https://github.com/ReiKatari/STORM_WINDOS/issues`.
