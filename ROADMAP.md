# GORU PROXY — implementation checklist

This checklist tracks real implementation, not just visible controls. A feature is complete only after it is implemented and tested on Android.

## 1. Proxy engine
- [ ] HTTP and HTTPS proxy profiles
- [ ] SOCKS4 and SOCKS5 proxy profiles
- [ ] Add, edit, duplicate, delete, import and export profiles
- [ ] Encrypted credential storage using Android Keystore
- [ ] Protocol-aware connection test, latency and error reporting
- [ ] Browser traffic routed through the selected proxy
- [ ] Per-tab proxy selection and direct mode
- [ ] Bypass rules, custom DNS, health checks and failover
- [ ] Reconnect/rotation for compatible proxy providers
- [ ] Exit IP and geo information obtained from the verified exit IP

## 2. Browser
- [ ] Chromium-based browser engine (not a WebView-only substitute)
- [ ] 1 default tab; maximum 100 tabs
- [ ] Independent tab storage partitions: cookies, cache, local/session storage, IndexedDB and service workers
- [ ] Per-tab proxy and persistent session restore
- [ ] Mobile/desktop mode, fullscreen, bookmarks and history
- [ ] Find-in-page, downloads, reader mode, translation
- [ ] Screenshots, full-page capture, PDF export, website shortcuts and split screen
- [ ] Tab search, groups, colours, pin/lock, duplicate and recently closed tabs

## 3. Per-tab privacy and fingerprint controls
- [ ] One-tap per-tab clear of cookies, cache and all site storage
- [ ] Reload current page after clearing; leave other tabs untouched
- [ ] Regenerate fingerprint after a clear, with a stable fingerprint until regenerated
- [ ] Device and web fingerprint controls (UA, language/timezone, screen, Canvas, WebGL, audio, fonts and related signals)
- [ ] Tracker/ad and popup blocking, HTTPS-only, third-party cookie controls
- [ ] Incognito, permission manager, WebRTC privacy and clear-on-close/exit

Fingerprint randomization cannot guarantee anonymity or prevent correlation through accounts, IP addresses, operating-system signals or other browser characteristics.

## 4. Downloads
- [ ] Download queue, simultaneous downloads, pause/resume and retry
- [ ] Folder selection, progress/speed, history and file management

## 5. Floating controls and app security
- [ ] Movable floating proxy ON/OFF control and quick profile switching
- [ ] Long-press settings, last-profile restore and status indicator
- [ ] App lock with PIN/biometrics, private-tab lock and session timeout
- [ ] Encrypted bookmarks/passwords and settings backup

## 6. Whole-phone VPN
- [ ] Android VpnService permission and foreground service
- [ ] Actual tunnel routing for device traffic through supported proxy protocols
- [ ] Connection lifecycle, DNS handling, reconnect and failover
- [ ] Explicit disclosure of unsupported traffic/protocol limitations

Android does not allow an ordinary app to silently erase another installed app's private data. App isolation/clearing can only be offered inside GORU PROXY's own storage/container or on appropriately privileged managed devices.

## 7. UI and personalization
- [x] Lightweight colourful dark dashboard foundation
- [ ] Light/dark theme
- [ ] Accent colours, backgrounds and gradient choices
- [ ] Floating-button customization and animation settings
- [ ] Responsive phone/tablet layouts and accessibility

## Build status
The current repository contains an initial Compose dashboard and a GitHub Actions debug-APK workflow. The dashboard's connect button is a visual preview only. No proxy tunnel, VPN tunnel, isolated browser engine or browser privacy feature should be considered complete until implemented and tested.
