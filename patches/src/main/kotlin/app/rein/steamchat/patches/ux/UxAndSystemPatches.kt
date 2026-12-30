package app.rein.steamchat.patches.ux

import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.util.returnEarly
import app.rein.steamchat.patches.shared.AppStateOnHostPauseFingerprint
import app.rein.steamchat.patches.shared.Constants.COMPATIBILITY_STEAM_CHAT
import app.rein.steamchat.patches.shared.Constants.WINDOW_TWEAKS_CLASS
import app.rein.steamchat.patches.shared.ReactNativeHostUseDevSupportFingerprint
import app.rein.steamchat.patches.shared.activityLifecycleHookPatch
import app.rein.steamchat.patches.shared.extensionMethodFingerprint

@Suppress("unused")
val keepScreenAwakePatch = patch(
    name = "Keep screen awake",
    description = "Adds FLAG_KEEP_SCREEN_ON to MainActivity so the screen does not sleep while Steam Chat is open.",
    default = false,
    category = "UX",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(activityLifecycleHookPatch)

    execute {
        extensionMethodFingerprint(
            definingClass = WINDOW_TWEAKS_CLASS,
            name = "keepScreenAwake",
            returnType = "Z",
        ).method.returnEarly(true)
    }
}

@Suppress("unused")
val preventBackgroundDisconnectPatch = patch(
    name = "Prevent background disconnect",
    description = "Prevents React Native's AppStateModule from immediately reporting background pauses so quick app switches do not drop the Steam CM WebSocket.",
    default = false,
    category = "UX",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)

    execute {
        AppStateOnHostPauseFingerprint.method.returnEarly()
    }
}

@Suppress("unused")
val enableLandscapeAndMultiWindowPatch = patch(
    name = "Enable landscape and multi-window",
    description = "Unlocks full landscape rotation, tablet layouts, and Android split-screen multi-window support on MainActivity.",
    default = true,
    category = "UX",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("activity")
                .firstOrNull { it.attribute("android:name")?.endsWith(".MainActivity") == true }
                ?.apply {
                    setAttribute("android:screenOrientation", "unspecified")
                    setAttribute("android:resizeableActivity", "true")
                }
        }
    }
}

@Suppress("unused")
val unlockScreenshotsPatch = patch(
    name = "Unlock screenshots",
    description = "Clears FLAG_SECURE on MainActivity so screenshots and screen recordings are always allowed.",
    default = false,
    category = "UX",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(activityLifecycleHookPatch)

    execute {
        extensionMethodFingerprint(
            definingClass = WINDOW_TWEAKS_CLASS,
            name = "unlockScreenshots",
            returnType = "Z",
        ).method.returnEarly(true)
    }
}

@Suppress("unused")
val enableAndroidBackupPatch = patch(
    name = "Enable Android backup",
    description = "Sets android:allowBackup=\"true\" in AndroidManifest.xml so Steam Chat app data can be backed up via ADB or Android backup tools.",
    default = true,
    category = "System",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)

    execute {
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.elements("application").first().setAttribute("android:allowBackup", "true")
        }
    }
}

@Suppress("unused")
val enableDeveloperToolsPatch = patch(
    name = "Enable developer tools",
    description = "Power-user debugging tools: enable Chrome DevTools WebView inspection and/or React Native's built-in Dev Menu.",
    default = false,
    category = "Developer",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(activityLifecycleHookPatch)

    val enableWebViewDebugging by booleanOption(
        key = "enableWebViewDebugging",
        default = true,
        title = "Enable WebView debugging",
        description = "Calls WebView.setWebContentsDebuggingEnabled(true) at startup for chrome://inspect.",
    )

    val enableReactNativeDevMenu by booleanOption(
        key = "enableReactNativeDevMenu",
        default = false,
        title = "Enable React Native dev menu",
        description = "Returns true from ReactNativeHost.getUseDeveloperSupport() to unlock the RN dev menu.",
    )

    execute {
        if (enableWebViewDebugging == true) {
            extensionMethodFingerprint(
                definingClass = WINDOW_TWEAKS_CLASS,
                name = "enableWebViewDebugging",
                returnType = "Z",
            ).method.returnEarly(true)
        }

        if (enableReactNativeDevMenu == true) {
            ReactNativeHostUseDevSupportFingerprint.method.returnEarly(true)
        }
    }
}
