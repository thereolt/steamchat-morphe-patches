package app.rein.steamchat.patches.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.patch.patch
import app.rein.steamchat.patches.shared.Constants.EXTENSION_PATH
import app.rein.steamchat.patches.shared.Constants.STEAM_CM_FILTER_CLASS
import app.rein.steamchat.patches.shared.Constants.WINDOW_TWEAKS_CLASS
import com.android.tools.smali.dexlib2.Opcode

/**
 * Shared internal patch that installs the outgoing & incoming Steam CM binary WebSocket hooks
 * into React Native's WebSocketModule exactly once, regardless of how many CM patches are enabled.
 */
internal val steamCmWebSocketHookPatch = patch {
    extendWith(EXTENSION_PATH)

    execute {
        WebSocketSendBinaryStringFingerprint.method.addInstructionsWithLabels(
            0,
            """
                invoke-static { p1 }, $STEAM_CM_FILTER_CLASS->filterOutgoingBase64(Ljava/lang/String;)Ljava/lang/String;
                move-result-object p1
                if-nez p1, :continue_send
                return-void
                :continue_send
                nop
            """.trimIndent(),
        )

        WebSocketSendBinaryByteStringFingerprint.method.addInstructionsWithLabels(
            0,
            """
                invoke-virtual { p1 }, Lokio/ByteString;->toByteArray()[B
                move-result-object v0
                invoke-static { v0 }, $STEAM_CM_FILTER_CLASS->filterOutgoingBytes([B)[B
                move-result-object v1
                if-nez v1, :not_dropped
                return-void
                :not_dropped
                if-eq v0, v1, :unchanged
                invoke-static { v1 }, Lokio/ByteString;->of([B)Lokio/ByteString;
                move-result-object p1
                :unchanged
                nop
            """.trimIndent(),
        )

        WebSocketOnMessageByteStringFingerprint.method.addInstructionsWithLabels(
            0,
            """
                invoke-virtual { p2 }, Lokio/ByteString;->toByteArray()[B
                move-result-object v0
                invoke-static { v0 }, $STEAM_CM_FILTER_CLASS->filterIncomingBytes([B)[B
                move-result-object v1
                if-nez v1, :not_dropped
                return-void
                :not_dropped
                if-eq v0, v1, :unchanged
                invoke-static { v1 }, Lokio/ByteString;->of([B)Lokio/ByteString;
                move-result-object p2
                :unchanged
                nop
            """.trimIndent(),
        )
    }
}

/**
 * Shared internal patch that hooks MainActivity.onCreate and MainApplication.onCreate once for
 * window flags, AMOLED system bars, and WebView debugging.
 */
internal val activityLifecycleHookPatch = patch {
    extendWith(EXTENSION_PATH)

    execute {
        MainActivityOnCreateFingerprint.method.apply {
            val returnIndex = implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
            addInstructions(
                returnIndex,
                """
                    invoke-static { p0 }, $WINDOW_TWEAKS_CLASS->onActivityCreate(Landroid/app/Activity;)V
                """.trimIndent(),
            )
        }

        MainApplicationOnCreateFingerprint.method.apply {
            val returnIndex = implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
            addInstructions(
                returnIndex,
                """
                    invoke-static {}, $WINDOW_TWEAKS_CLASS->onApplicationCreate()V
                """.trimIndent(),
            )
        }
    }
}
