# GORU PROXY

A single-tab Android browser prototype with an app-local WebView proxy setting, address lock, navigation controls, and website-data cleanup.

## Build
Open with Android Studio or run `gradle assembleDebug` with Android SDK and JDK 17 installed. GitHub Actions builds a debug APK on push or manual dispatch.

## Current implementation notes
- Uses Android System WebView (Chromium-based), not a separately bundled full Chromium engine.
- Proxy override is applied through AndroidX WebKit to this app's WebView process only. This initial prototype exposes HTTP proxy host/port; SOCKS variants and authenticated proxy credentials are not implemented yet.
- Fresh profile currently rotates the User-Agent string after clearing app WebView cookies/cache/storage. This is not a complete browser-fingerprint reset; WebView/device-controlled fingerprint surfaces cannot all be randomized reliably.
- Country and exit IP display depends on a successful lookup through the active proxy.
