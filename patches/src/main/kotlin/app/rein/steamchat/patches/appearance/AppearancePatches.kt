package app.rein.steamchat.patches.appearance

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.util.returnEarly
import app.rein.steamchat.patches.shared.BackgroundStyleSetColorFingerprint
import app.rein.steamchat.patches.shared.Constants.AMOLED_THEME_CLASS
import app.rein.steamchat.patches.shared.Constants.COMPATIBILITY_STEAM_CHAT
import app.rein.steamchat.patches.shared.Constants.EXTENSION_PATH
import app.rein.steamchat.patches.shared.Constants.WINDOW_TWEAKS_CLASS
import app.rein.steamchat.patches.shared.StatusBarSetColorFingerprint
import app.rein.steamchat.patches.shared.ValveHelpersShareImageFingerprint
import app.rein.steamchat.patches.shared.activityLifecycleHookPatch
import app.rein.steamchat.patches.shared.extensionMethodFingerprint
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction

private val HEX_COLOR_REGEX = Regex("^#?[0-9a-fA-F]{6}$")

@Suppress("unused")
val amoledThemePatch = patch(
    name = "AMOLED black theme",
    description = "Remaps Steam Chat's dark grey surfaces, system bars, and splash screen to true OLED black while preserving accents and status colors.",
    default = true,
    category = "Appearance",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(activityLifecycleHookPatch)
    extendWith(EXTENSION_PATH)

    val baseBackgroundColor by stringOption(
        key = "baseBackgroundColor",
        default = "#000000",
        values = mapOf(
            "Pure AMOLED Black" to "#000000",
            "Obsidian Dark" to "#08090B",
            "Linear Charcoal" to "#0B0C0E",
        ),
        title = "Base background color",
        description = "Hex color (#RRGGBB) used for primary canvas, splash screen, and system bars.",
        validator = { it != null && HEX_COLOR_REGEX.matches(it.trim()) },
    )

    execute {
        val cleanHex = baseBackgroundColor!!.trim().removePrefix("#").uppercase()
        val normalizedColor = "#$cleanHex"
        val argbInt = (0xFF000000L or cleanHex.toLong(16)).toInt()

        extensionMethodFingerprint(
            definingClass = AMOLED_THEME_CLASS,
            name = "baseColor",
            returnType = "I",
        ).method.returnEarly(argbInt)

        extensionMethodFingerprint(
            definingClass = WINDOW_TWEAKS_CLASS,
            name = "applyAmoledBars",
            returnType = "Z",
        ).method.returnEarly(true)

        BackgroundStyleSetColorFingerprint.method.addInstructions(
            0,
            """
                invoke-static { p1 }, $AMOLED_THEME_CLASS->remapBackgroundColor(Ljava/lang/Integer;)Ljava/lang/Integer;
                move-result-object p1
            """.trimIndent(),
        )

        StatusBarSetColorFingerprint.method.addInstructions(
            0,
            """
                invoke-static { p1, p2 }, $AMOLED_THEME_CLASS->remapStatusBarColor(D)D
                move-result-wide p1
            """.trimIndent(),
        )

        resourceXml("res/values/colors.xml").use { xml ->
            xml.resourceOrNull("background_color")?.text = normalizedColor
            xml.resourceOrNull("splashscreen_background")?.text = normalizedColor
        }
    }
}

@Suppress("unused")
val changeAppNamePatch = patch(
    name = "Change app name",
    description = "Customizes the Steam Chat launcher label and makes image sharing resolve the FileProvider authority dynamically (fixes sharing on cloned builds).",
    default = false,
    category = "Appearance",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    extendWith(EXTENSION_PATH)

    val appName by stringOption(
        key = "appName",
        default = "Steam Chat+",
        title = "App name",
        description = "Launcher display name for the patched Steam Chat app.",
        required = true,
        validator = { !it.isNullOrBlank() },
    )

    execute {
        val customName = appName!!.trim()
        resourceXml("res/values/strings.xml").use { xml ->
            xml.resource("app_name").text = customName
        }

        // Fix ValveHelpersModule.ShareImage hardcoded FileProvider authority so cloned APKs can share images.
        ValveHelpersShareImageFingerprint.apply {
            val getUriCallIndex = instructionMatches[1].index
            val invoke = method.implementation!!.instructions.elementAt(getUriCallIndex) as? FiveRegisterInstruction
                ?: throw PatchException("Unexpected instruction at FileProvider.getUriForFile call")
            val ctxReg = invoke.registerC
            val authReg = invoke.registerD
            method.addInstructions(
                getUriCallIndex,
                """
                    invoke-static { v$ctxReg }, $WINDOW_TWEAKS_CLASS->getFileProviderAuthority(Landroid/content/Context;)Ljava/lang/String;
                    move-result-object v$authReg
                """.trimIndent(),
            )
        }
    }
}
