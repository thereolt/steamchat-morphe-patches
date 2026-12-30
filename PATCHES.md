# Patches

> Generated from `patches-list.json` — **v1.0.0-dev.2** (`dev`) · **15 patches** across **1 app** · back to [README](README.md)

---

## Steam Chat (com.valvesoftware.android.steam.friendsui)

<img src="https://publicmetadata.co.uk/com.valvesoftware.android.steam.friendsui" width="48" height="48" alt="">

**Supported versions:** `1.1`

| Patch | Details |
|---|---|
| **AMOLED black theme** | Remaps Steam Chat's dark grey surfaces, system bars, and splash screen to true OLED black while preserving accents and status colors.<br><sub>Options: Base background color</sub> |
| **Block Steam telemetry** | Drops outgoing Steam usability metrics, React usage stats, client error reports, and experiment impression RPCs. |
| **Block mobile push registration** | Blocks MobileDevice.RegisterMobileDevice#1 and suppresses FCM token registration. Note: disables mobile push notifications. |
| **Bypass Steam link filter** | Unwraps steamcommunity.com/linkfilter redirects directly to their target URL and optionally strips tracking parameters (utm_*, fbclid, gclid, si, igsh, etc.).<br><sub>Options: Strip tracking parameters</sub> |
| **Change app name** | Customizes the Steam Chat launcher label and makes image sharing resolve the FileProvider authority dynamically (fixes sharing on cloned builds).<br><sub>Options: App name</sub> |
| **Disable read receipts** | Blocks outgoing Steam read acknowledgements so chats remain unread until you reply.<br><sub>Options: Block DM read receipts, Block group chat read receipts</sub> |
| **Enable Android backup** | Sets android:allowBackup="true" in AndroidManifest.xml so Steam Chat app data can be backed up via ADB or Android backup tools. |
| **Enable developer tools** | Power-user debugging tools: enable Chrome DevTools WebView inspection and/or React Native's built-in Dev Menu.<br><sub>Options: Enable WebView debugging, Enable React Native dev menu</sub> |
| **Enable landscape and multi-window** | Unlocks full landscape rotation, tablet layouts, and Android split-screen multi-window support on MainActivity. |
| **Hide typing indicator** | Prevents Steam Chat from sending typing notifications to friends while you type. |
| **Keep deleted group chat messages** | Filters incoming ChatRoomClient.NotifyChatMessageModified#1 events (including inside compressed Multi packets) so deleted group messages stay visible. |
| **Keep screen awake** | Adds FLAG_KEEP_SCREEN_ON to MainActivity so the screen does not sleep while Steam Chat is open. |
| **Prevent background disconnect** | Prevents React Native's AppStateModule from immediately reporting background pauses so quick app switches do not drop the Steam CM WebSocket. |
| **Spoof presence and block auto-away** | Controls outgoing Steam ClientChangeStatus packets: prevent automatic idle/away transitions, strip the mobile client flag, or force a fixed persona state.<br><sub>Options: Prevent auto-away, Strip mobile client flag, Force persona state</sub> |
| **Unlock screenshots** | Clears FLAG_SECURE on MainActivity so screenshots and screen recordings are always allowed. |

---
