package app.rein.steamchat.patches.chat

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.rein.steamchat.patches.shared.Constants.COMPATIBILITY_STEAM_CHAT
import app.rein.steamchat.patches.shared.Constants.STEAM_CM_FILTER_CLASS
import app.rein.steamchat.patches.shared.extensionMethodFingerprint
import app.rein.steamchat.patches.shared.steamCmWebSocketHookPatch

@Suppress("unused")
val keepDeletedGroupMessagesPatch = patch(
    name = "Keep deleted group chat messages",
    description = "Filters incoming ChatRoomClient.NotifyChatMessageModified#1 events (including inside compressed Multi packets) so deleted group messages stay visible.",
    default = true,
    category = "Chat",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    dependsOn(steamCmWebSocketHookPatch)

    execute {
        extensionMethodFingerprint(
            definingClass = STEAM_CM_FILTER_CLASS,
            name = "keepDeletedMessages",
            returnType = "Z",
        ).method.returnEarly(true)
    }
}
