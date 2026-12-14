# 🚀 RNA. TV — v3.9.1 Release

### 📥 Downloads
- 📱 **[Download Release APK (`RNA-v3.9.1-github.apk`)](https://github.com/frosty-sys/rnatv/releases/download/v3.9.1/RNA-v3.9.1-github.apk)** *(Supports in-app auto updates)*
- 📂 **[Download Source Code (`RNA-v3.9.1.source-code.zip`)](https://github.com/frosty-sys/rnatv/releases/download/v3.9.1/RNA-v3.9.1.source-code.zip)**

---

### ✨ What's New in v3.9.1

- **Android 11 TV Keyboard & Search Focus Fix**: Resolved the bug (reported on OnePlus Y Series Android 11 TVs) where typing in the launcher search bar or built-in browser trapped D-Pad focus or blocked submission with both **RNA TV Keyboard** and third-party IMEs like LeanKeyboard. Enter/Search now submits and hides the keyboard cleanly, Back always dismisses the IME, D-Pad directional keys escape text fields smoothly, and System IME / overlay keyboard conflicts are eliminated.
- **Background & Overlay Video Auto-Pause Fix**: Fixed live video wallpapers and overlay/WebView background videos pausing automatically after ~2 seconds. Removed the aggressive lag auto-pause kill switch, eliminated mid-playback surface buffer resets, added seamless completion loop recovery, and stopped the fast browser optimizer from force-pausing media elements.
- **Full-Featured Ultra Performance Browser**: Brought Ultra Performance Mode's browser up to full parity with the standard RNA. Browser while staying ultra-lightweight — now includes shared Bookmarks & Bookmarks Manager, shared History Manager, Private/Incognito Mode with automatic wipe on exit, Desktop/Mobile user-agent switching, Virtual Mouse pointer mode, Zoom In/Out, HTML5 fullscreen video, Downloads via Android DownloadManager, Quick Sites speed dial, and the fixed D-Pad/IME-safe URL modal.
- **Unified Material 3 Control Panel (Standard & Ultra Modes)**: Redesigned both the Standard and Ultra Performance Control Panels to share the same cohesive M3 dark tonal aesthetic as the Wallpaper Picker (`#141620` surface, `#1A1D2B` rail, `#1E2130` cards, and circular SVG icon badges). Added a proper SVG icon badge beside the Control Panel title, replaced the section color dot with the active section's SVG icon badge, and synced the v3.9 Home toggles (Screen Time tile, Now Playing mini-player, and Home Widgets) into Ultra Mode.
- **Developer Documentation (`AI_SYSTEM.md` & `README.md`)**: Added `AI_SYSTEM.md` detailing RNA. TV's keyless multi-provider AI router, free endpoints & models, adaptive reliability scoring, inline `$start` tool directives, autonomous screen agent, and a standalone Kotlin reimplementation guide, and updated `README.md` with the current `com/frosty-sys/` project structure.

---

## 📋 Upgrade Notes
- **Direct Update**: Install over your existing RNA. TV installation or update directly via the in-app **Updates** drawer. All saved chats, paired remotes, triggers, parental settings, bookmarks, and custom launcher layouts are fully preserved.
