package app.rein.steamchat.patches.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

// ---- React Native WebSocketModule (Steam CM binary transport) ----

internal object WebSocketSendBinaryStringFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/modules/websocket/WebSocketModule;",
    name = "sendBinary",
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "D"),
)

internal object WebSocketSendBinaryByteStringFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/modules/websocket/WebSocketModule;",
    name = "sendBinary",
    returnType = "V",
    parameters = listOf("Lokio/ByteString;", "I"),
)

internal object WebSocketOnMessageByteStringFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/modules/websocket/WebSocketModule$",
    name = "onMessage",
    returnType = "V",
    parameters = listOf("Lokhttp3/WebSocket;", "Lokio/ByteString;"),
)

// ---- React Native Intent / Links ----

internal object IntentOpenUrlFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/modules/intent/IntentModule;",
    name = "openURL",
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Lcom/facebook/react/bridge/Promise;"),
)

// ---- React Native UI & StatusBar (AMOLED Theme) ----

internal object BackgroundStyleSetColorFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/uimanager/BackgroundStyleApplicator;",
    name = "setBackgroundColor",
    isStatic = true,
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Ljava/lang/Integer;"),
)

internal object StatusBarSetColorFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/modules/statusbar/StatusBarModule;",
    name = "setColor",
    returnType = "V",
    parameters = listOf("D", "Z"),
)

// ---- React Native AppState ----

internal object AppStateOnHostPauseFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/react/modules/appstate/AppStateModule;",
    name = "onHostPause",
    returnType = "V",
    parameters = emptyList(),
)

// ---- Valve Steam Chat Native Classes ----

internal object MainActivityOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/valvesoftware/android/steam/friendsui/MainActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

internal object MainApplicationOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/valvesoftware/android/steam/friendsui/MainApplication;",
    name = "onCreate",
    returnType = "V",
    parameters = emptyList(),
)

internal object ReactNativeHostUseDevSupportFingerprint : Fingerprint(
    definingClass = "Lcom/valvesoftware/android/steam/friendsui/MainApplication$",
    name = "getUseDeveloperSupport",
    returnType = "Z",
    parameters = emptyList(),
)

internal object ValveNotificationsGetFcmTokenFingerprint : Fingerprint(
    definingClass = "Lcom/valvesoftware/android/steam/friendsui/ValveNotificationsModule;",
    name = "getFcmDeviceToken",
    returnType = "V",
    parameters = listOf("Lcom/facebook/react/bridge/Promise;"),
)

internal object ValveHelpersShareImageFingerprint : Fingerprint(
    definingClass = "Lcom/valvesoftware/android/steam/friendsui/ValveHelpersModule;",
    name = "ShareImage",
    returnType = "V",
    parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;", "Ljava/lang/String;"),
    filters = listOf(
        string("com.valvesoftware.android.steam.friendsui.provider"),
        methodCall(
            definingClass = "Landroidx/core/content/FileProvider;",
            name = "getUriForFile",
        ),
    ),
)

// ---- Helper factory for extension flag methods ----

internal fun extensionMethodFingerprint(
    definingClass: String,
    name: String,
    returnType: String,
) = Fingerprint(
    definingClass = definingClass,
    name = name,
    isStatic = true,
    returnType = returnType,
    parameters = emptyList(),
)
