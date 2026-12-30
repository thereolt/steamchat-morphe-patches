package app.rein.steamchat.patches.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.util.returnEarly
import app.rein.steamchat.patches.shared.Constants.COMPATIBILITY_STEAM_CHAT
import app.rein.steamchat.patches.shared.Constants.STEAM_CM_FILTER_CLASS
import app.rein.steamchat.patches.shared.ValveNotificationsGetFcmTokenFingerprint
import app.rein.steamchat.patches.shared.extensionMethodFingerprint
import app.rein.steamchat.patches.shared.steamCmWebSocketHookPatch

@Suppress("unused")
val hideTypingIndicatorPatch = patch(
    name = "Hide typing indicator",
    description = "Prevents Steam Chat from sending typing notifications to friends while you type.",
    default = true,
    category = "Privacy",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(steamCmWebSocketHookPatch)

    execute {
        extensionMethodFingerprint(
            definingClass = STEAM_CM_FILTER_CLASS,
            name = "hideTypingIndicator",
            returnType = "Z",
        ).method.returnEarly(true)
    }
}

@Suppress("unused")
val disableReadReceiptsPatch = patch(
    name = "Disable read receipts",
    description = "Blocks outgoing Steam read acknowledgements so chats remain unread until you reply.",
    default = false,
    category = "Privacy",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(steamCmWebSocketHookPatch)

    val blockDms by booleanOption(
        key = "blockDmReadReceipts",
        default = true,
        title = "Block DM read receipts",
        description = "Drops outgoing FriendMessages.AckMessage#1 frames for 1-on-1 chats.",
    )

    val blockGroups by booleanOption(
        key = "blockGroupReadReceipts",
        default = true,
        title = "Block group chat read receipts",
        description = "Drops outgoing ChatRoom.AckChatMessage#1 frames for group chats.",
    )

    execute {
        if (blockDms == true) {
            extensionMethodFingerprint(
                definingClass = STEAM_CM_FILTER_CLASS,
                name = "blockDmReadReceipts",
                returnType = "Z",
            ).method.returnEarly(true)
        }
        if (blockGroups == true) {
            extensionMethodFingerprint(
                definingClass = STEAM_CM_FILTER_CLASS,
                name = "blockGroupReadReceipts",
                returnType = "Z",
            ).method.returnEarly(true)
        }
    }
}

@Suppress("unused")
val blockSteamTelemetryPatch = patch(
    name = "Block Steam telemetry",
    description = "Drops outgoing Steam usability metrics, React usage stats, client error reports, and experiment impression RPCs.",
    default = true,
    category = "Privacy",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(steamCmWebSocketHookPatch)

    execute {
        extensionMethodFingerprint(
            definingClass = STEAM_CM_FILTER_CLASS,
            name = "blockTelemetry",
            returnType = "Z",
        ).method.returnEarly(true)
    }
}

@Suppress("unused")
val spoofPresencePatch = patch(
    name = "Spoof presence and block auto-away",
    description = "Controls outgoing Steam ClientChangeStatus packets: prevent automatic idle/away transitions, strip the mobile client flag, or force a fixed persona state.",
    default = false,
    category = "Privacy",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(steamCmWebSocketHookPatch)

    val preventAutoAway by booleanOption(
        key = "preventAutoAway",
        default = true,
        title = "Prevent auto-away",
        description = "Drops automatic idle/away/snooze status downgrades sent by the mobile app.",
    )

    val stripMobileFlag by booleanOption(
        key = "stripMobileFlag",
        default = true,
        title = "Strip mobile client flag",
        description = "Clears ClientTypeMobile (0x0200) from outgoing ClientChangeStatus persona_state_flags.",
    )

    val forcePersonaState by stringOption(
        key = "forcePersonaState",
        default = "default",
        values = mapOf(
            "Keep original" to "default",
            "Online" to "online",
            "Away" to "away",
            "Busy" to "busy",
            "Snooze" to "snooze",
            "Invisible" to "invisible",
        ),
        title = "Force persona state",
        description = "Optionally rewrite outgoing Steam Chat persona_state to a fixed status.",
    )

    execute {
        if (preventAutoAway == true) {
            extensionMethodFingerprint(
                definingClass = STEAM_CM_FILTER_CLASS,
                name = "preventAutoAway",
                returnType = "Z",
            ).method.returnEarly(true)
        }

        if (stripMobileFlag == true) {
            extensionMethodFingerprint(
                definingClass = STEAM_CM_FILTER_CLASS,
                name = "stripMobileFlag",
                returnType = "Z",
            ).method.returnEarly(true)
        }

        val stateCode = when (forcePersonaState?.lowercase()) {
            "online" -> 1
            "busy" -> 2
            "away" -> 3
            "snooze" -> 4
            "invisible" -> 7
            else -> -1
        }
        if (stateCode >= 0) {
            extensionMethodFingerprint(
                definingClass = STEAM_CM_FILTER_CLASS,
                name = "forcedPersonaState",
                returnType = "I",
            ).method.returnEarly(stateCode)
        }
    }
}

@Suppress("unused")
val blockMobilePushRegistrationPatch = patch(
    name = "Block mobile push registration",
    description = "Blocks MobileDevice.RegisterMobileDevice#1 and suppresses FCM token registration. Note: disables mobile push notifications.",
    default = false,
    category = "Privacy",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(steamCmWebSocketHookPatch)

    execute {
        extensionMethodFingerprint(
            definingClass = STEAM_CM_FILTER_CLASS,
            name = "blockMobileDeviceRegistration",
            returnType = "Z",
        ).method.returnEarly(true)

        // Resolve getFcmDeviceToken(Promise) with an empty string instead of registering with Firebase.
        ValveNotificationsGetFcmTokenFingerprint.method.addInstructions(
            0,
            """
                const-string v0, ""
                invoke-interface { p1, v0 }, Lcom/facebook/react/bridge/Promise;->resolve(Ljava/lang/Object;)V
                return-void
            """.trimIndent(),
        )
    }
}
