# Steam Chat Morphe Patches

Custom [Morphe](https://morphe.software) patches for Valve's **Steam Chat** Android app (`com.valvesoftware.android.steam.friendsui`).

## About

Privacy, Steam CM WebSocket protocol hooks, true AMOLED black theming, linkfilter/tracker stripping, and UX improvements for Steam Chat—built cleanly against React Native's native layer and Valve's unobfuscated Android modules without fragile Hermes bytecode hacks.

### How to use these patches

Tap the button below, or manually add this repository URL in **Morphe Manager → Patch sources**:
`https://github.com/thereolt/steamchat-morphe-patches`

<a href="https://morphe.software/add-source?github=thereolt/steamchat-morphe-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## Patches list

<!-- PATCHES_START -->
#### The patch list will be generated automatically on release.
<!-- PATCHES_END -->

### Highlights

- **Privacy & Steam CM protocol hooks:** Hide typing indicator, disable DM/group read receipts, block Steam telemetry/analytics RPCs, spoof presence & block auto-away, opt-in block mobile push registration.
- **Chat:** Keep deleted group chat messages (filters incoming `ChatRoomClient.NotifyChatMessageModified#1`, including inside compressed `CMsgMulti` packets).
- **Links & Web:** Bypass `steamcommunity.com/linkfilter` redirects and strip common tracking query parameters (`utm_*`, `fbclid`, `gclid`, `si`, `igsh`, etc.).
- **Appearance:** True AMOLED black theme (`#000000` configurable hex) remapping React Native surfaces, status/navigation bars, and splash screen while preserving accents and status colors; customizable app name + dynamic FileProvider fix for cloned builds.
- **UX & System:** Keep screen awake, prevent background WebSocket disconnect, enable landscape/tablet multi-window, unlock screenshots, enable Android backup, and opt-in WebView / React Native developer tools.

### Building locally

- Run `./gradlew buildAndroid`
- The built `.mpp` bundle is output to `patches/build/libs/patches-*.mpp`
- Apply with Morphe Manager or [Morphe Desktop](https://github.com/MorpheApp/morphe-desktop).

## License

Rein's Steam Chat Patches are licensed under the [GNU General Public License v3.0](LICENSE).
