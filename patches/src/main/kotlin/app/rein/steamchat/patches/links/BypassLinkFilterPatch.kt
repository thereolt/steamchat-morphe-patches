package app.rein.steamchat.patches.links

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.rein.steamchat.patches.shared.Constants.COMPATIBILITY_STEAM_CHAT
import app.rein.steamchat.patches.shared.Constants.EXTENSION_PATH
import app.rein.steamchat.patches.shared.Constants.LINK_FILTER_CLASS
import app.rein.steamchat.patches.shared.IntentOpenUrlFingerprint
import app.rein.steamchat.patches.shared.extensionMethodFingerprint

@Suppress("unused")
val bypassLinkFilterPatch = patch(
    name = "Bypass Steam link filter",
    description = "Unwraps steamcommunity.com/linkfilter redirects directly to their target URL and optionally strips tracking parameters (utm_*, fbclid, gclid, si, igsh, etc.).",
    default = true,
    category = "Links & Web",
) {
    compatibleWith(COMPATIBILITY_STEAM_CHAT)
    extendWith(EXTENSION_PATH)

    val stripTracking by booleanOption(
        key = "stripTrackingParams",
        default = true,
        title = "Strip tracking parameters",
        description = "Removes utm_*, fbclid, gclid, si, igsh, ref_src, and similar tracking query parameters.",
    )

    execute {
        if (stripTracking == false) {
            extensionMethodFingerprint(
                definingClass = LINK_FILTER_CLASS,
                name = "stripTrackingParams",
                returnType = "Z",
            ).method.returnEarly(false)
        }

        IntentOpenUrlFingerprint.method.addInstructions(
            0,
            """
                invoke-static { p1 }, $LINK_FILTER_CLASS->sanitizeUrl(Ljava/lang/String;)Ljava/lang/String;
                move-result-object p1
            """.trimIndent(),
        )
    }
}
