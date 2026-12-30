package app.rein.steamchat.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val EXTENSION_PATH = "extensions/extension.mpe"

    const val STEAM_CM_FILTER_CLASS = "Lapp/rein/steamchat/extension/SteamCmFilter;"
    const val LINK_FILTER_CLASS = "Lapp/rein/steamchat/extension/LinkFilterPatch;"
    const val AMOLED_THEME_CLASS = "Lapp/rein/steamchat/extension/AmoledThemePatch;"
    const val WINDOW_TWEAKS_CLASS = "Lapp/rein/steamchat/extension/WindowTweaksPatch;"

    val COMPATIBILITY_STEAM_CHAT = Compatibility(
        name = "Steam Chat",
        packageName = "com.valvesoftware.android.steam.friendsui",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x1F2127,
        targets = listOf(
            // Future / other versions supported via resilient React Native & Valve fingerprints.
            AppTarget(
                version = null,
                isExperimental = true,
                minSdk = 26,
            ),
            // Verified end-to-end against Steam Chat v1.1 (versionCode 10167321).
            AppTarget(
                version = "1.1",
                minSdk = 26,
            ),
        ),
    )
}
