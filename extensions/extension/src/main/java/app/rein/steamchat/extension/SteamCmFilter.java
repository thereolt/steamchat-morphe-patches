package app.rein.steamchat.extension;

import android.util.Base64;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/**
 * Intercepts and filters Steam CM binary WebSocket frames passing through React Native's
 * WebSocketModule. All feature toggles are static getter methods patched at build time by
 * individual Morphe patches.
 */
@SuppressWarnings("unused")
public final class SteamCmFilter {
    private static final int PROTO_MASK = 0x80000000;
    private static final int EMSG_MASK = 0x7FFFFFFF;

    private static final int EMSG_MULTI = 1;
    private static final int EMSG_SERVICE_METHOD = 146;
    private static final int EMSG_SERVICE_METHOD_CALL_FROM_CLIENT = 151;
    private static final int EMSG_SERVICE_METHOD_SEND_TO_CLIENT = 152;
    private static final int EMSG_CLIENT_CHANGE_STATUS = 716;
    private static final int EMSG_CLIENT_FRIEND_MSG = 718;
    private static final int EMSG_SERVICE_METHOD_CALL_NON_AUTHED = 9804;

    private static final int CHAT_ENTRY_TYPE_TYPING = 2;
    private static final long PERSONA_FLAG_MOBILE = 0x0200L;

    private SteamCmFilter() {
    }

    // ---- Patched feature flags (overridden via returnEarly by individual Morphe patches) ----

    public static boolean hideTypingIndicator() {
        return false;
    }

    public static boolean blockDmReadReceipts() {
        return false;
    }

    public static boolean blockGroupReadReceipts() {
        return false;
    }

    public static boolean keepDeletedMessages() {
        return false;
    }

    public static boolean blockTelemetry() {
        return false;
    }

    public static boolean blockMobileDeviceRegistration() {
        return false;
    }

    public static boolean preventAutoAway() {
        return false;
    }

    public static boolean stripMobileFlag() {
        return false;
    }

    /**
     * -1 = keep original persona state; otherwise Steam EPersonaState
     * (1=Online, 2=Busy, 3=Away, 4=Snooze, 7=Invisible).
     */
    public static int forcedPersonaState() {
        return -1;
    }

    // ---- Hook entry points ----

    private static boolean hasAnyOutgoingFilter() {
        return hideTypingIndicator()
                || blockDmReadReceipts()
                || blockGroupReadReceipts()
                || blockTelemetry()
                || blockMobileDeviceRegistration()
                || preventAutoAway()
                || stripMobileFlag()
                || forcedPersonaState() >= 0;
    }

    /**
     * Called from WebSocketModule.sendBinary(String base64String, double socketID).
     * Returns null to drop the frame, the original string if untouched, or modified base64.
     */
    public static String filterOutgoingBase64(String base64String) {
        if (base64String == null || !hasAnyOutgoingFilter()) {
            return base64String;
        }
        try {
            byte[] decoded = Base64.decode(base64String, Base64.DEFAULT);
            byte[] filtered = filterOutgoingBytes(decoded);
            if (filtered == null) {
                return null;
            }
            if (filtered == decoded) {
                return base64String;
            }
            return Base64.encodeToString(filtered, Base64.NO_WRAP);
        } catch (Throwable ignored) {
            return base64String;
        }
    }

    /**
     * Called from WebSocketModule.sendBinary(ByteString byteString, int id) and filterOutgoingBase64.
     * Returns null to drop the frame, the same array reference if untouched, or a new array if rewritten.
     */
    public static byte[] filterOutgoingBytes(byte[] data) {
        if (data == null || data.length < 8 || !hasAnyOutgoingFilter()) {
            return data;
        }
        try {
            int rawEMsg = readInt32LE(data, 0);
            if ((rawEMsg & PROTO_MASK) == 0) {
                return data;
            }
            int eMsg = rawEMsg & EMSG_MASK;
            int headerLen = readInt32LE(data, 4);
            if (headerLen < 0 || 8 + headerLen > data.length) {
                return data;
            }
            int bodyOffset = 8 + headerLen;
            int bodyLen = data.length - bodyOffset;

            if (eMsg == EMSG_SERVICE_METHOD_CALL_FROM_CLIENT
                    || eMsg == EMSG_SERVICE_METHOD
                    || eMsg == EMSG_SERVICE_METHOD_CALL_NON_AUTHED) {
                String jobName = readStringField(data, 8, headerLen, 12);
                if (jobName == null) {
                    return data;
                }
                if (hideTypingIndicator() && "FriendMessages.SendMessage#1".equals(jobName)) {
                    long chatEntryType = readVarintField(data, bodyOffset, bodyLen, 2, -1L);
                    if (chatEntryType == CHAT_ENTRY_TYPE_TYPING) {
                        return null;
                    }
                }
                if (blockDmReadReceipts() && "FriendMessages.AckMessage#1".equals(jobName)) {
                    return null;
                }
                if (blockGroupReadReceipts() && "ChatRoom.AckChatMessage#1".equals(jobName)) {
                    return null;
                }
                if (blockMobileDeviceRegistration() && "MobileDevice.RegisterMobileDevice#1".equals(jobName)) {
                    return null;
                }
                if (blockTelemetry() && isTelemetryMethod(jobName)) {
                    return null;
                }
                return data;
            }

            if (eMsg == EMSG_CLIENT_FRIEND_MSG && hideTypingIndicator()) {
                long chatEntryType = readVarintField(data, bodyOffset, bodyLen, 2, -1L);
                if (chatEntryType == CHAT_ENTRY_TYPE_TYPING) {
                    return null;
                }
                return data;
            }

            if (eMsg == EMSG_CLIENT_CHANGE_STATUS) {
                return filterClientChangeStatus(data, bodyOffset, bodyLen);
            }

            return data;
        } catch (Throwable ignored) {
            return data;
        }
    }

    /**
     * Called from WebSocketModule$connect$2.onMessage(WebSocket, ByteString).
     * Returns null to drop the frame, the same array reference if untouched, or a rewritten array.
     */
    public static byte[] filterIncomingBytes(byte[] data) {
        if (data == null || data.length < 8 || !keepDeletedMessages()) {
            return data;
        }
        try {
            int rawEMsg = readInt32LE(data, 0);
            if ((rawEMsg & PROTO_MASK) == 0) {
                return data;
            }
            int eMsg = rawEMsg & EMSG_MASK;
            int headerLen = readInt32LE(data, 4);
            if (headerLen < 0 || 8 + headerLen > data.length) {
                return data;
            }

            if (eMsg == EMSG_SERVICE_METHOD || eMsg == EMSG_SERVICE_METHOD_SEND_TO_CLIENT) {
                if (isDeletedMessageNotification(data, 8, headerLen)) {
                    return null;
                }
                return data;
            }

            if (eMsg == EMSG_MULTI) {
                return filterIncomingMulti(data, 8 + headerLen, data.length - (8 + headerLen));
            }

            return data;
        } catch (Throwable ignored) {
            return data;
        }
    }

    // ---- Helpers ----

    private static boolean isTelemetryMethod(String jobName) {
        return jobName.startsWith("ClientMetrics.")
                || jobName.startsWith("ChatUsability.")
                || "ExperimentService.ReportProductImpressionsFromClient#1".equals(jobName);
    }

    private static boolean isDeletedMessageNotification(byte[] buf, int headerOffset, int headerLen) {
        String jobName = readStringField(buf, headerOffset, headerLen, 12);
        return "ChatRoomClient.NotifyChatMessageModified#1".equals(jobName);
    }

    private static byte[] filterClientChangeStatus(byte[] data, int bodyOffset, int bodyLen) {
        boolean preventIdle = preventAutoAway();
        boolean stripMobile = stripMobileFlag();
        int forcedState = forcedPersonaState();
        if (!preventIdle && !stripMobile && forcedState < 0) {
            return data;
        }

        if (preventIdle) {
            long personaState = readVarintField(data, bodyOffset, bodyLen, 1, -1L);
            long setByUser = readVarintField(data, bodyOffset, bodyLen, 5, -1L);
            long isIdle = readVarintField(data, bodyOffset, bodyLen, 8, -1L);
            if (isIdle == 1L || (setByUser == 0L && (personaState == 3L || personaState == 4L))) {
                return null;
            }
        }

        if (!stripMobile && forcedState < 0) {
            return data;
        }

        byte[] rewrittenBody = rewriteClientChangeStatusBody(data, bodyOffset, bodyLen, stripMobile, forcedState);
        if (rewrittenBody == null) {
            return data;
        }
        byte[] out = new byte[bodyOffset + rewrittenBody.length];
        System.arraycopy(data, 0, out, 0, bodyOffset);
        System.arraycopy(rewrittenBody, 0, out, bodyOffset, rewrittenBody.length);
        return out;
    }

    private static byte[] rewriteClientChangeStatusBody(
            byte[] buf,
            int offset,
            int len,
            boolean stripMobile,
            int forcedState
    ) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(len + 8);
        int pos = offset;
        int end = offset + len;
        boolean modified = false;
        boolean wrotePersonaState = false;

        while (pos < end) {
            int fieldStart = pos;
            long tag = readVarint(buf, pos, end);
            if (tag < 0) {
                return null;
            }
            pos = nextVarintPos(buf, pos, end);
            int fieldNum = (int) (tag >>> 3);
            int wireType = (int) (tag & 0x7);

            if (wireType == 0) {
                int nextPos = nextVarintPos(buf, pos, end);
                if (nextPos < 0) {
                    return null;
                }
                long val = readVarint(buf, pos, end);
                if (fieldNum == 1 && forcedState >= 0) {
                    if (val != forcedState) {
                        modified = true;
                    }
                    writeVarint(out, tag);
                    writeVarint(out, forcedState);
                    wrotePersonaState = true;
                } else if (fieldNum == 6 && stripMobile) {
                    long cleaned = val & ~PERSONA_FLAG_MOBILE;
                    if (cleaned != val) {
                        modified = true;
                    }
                    writeVarint(out, tag);
                    writeVarint(out, cleaned);
                } else {
                    out.write(buf, fieldStart, nextPos - fieldStart);
                }
                pos = nextPos;
            } else {
                int nextPos = skipFieldValue(buf, pos, end, wireType);
                if (nextPos < 0) {
                    return null;
                }
                out.write(buf, fieldStart, nextPos - fieldStart);
                pos = nextPos;
            }
        }

        if (forcedState >= 0 && !wrotePersonaState) {
            writeVarint(out, (1L << 3)); // field 1, varint
            writeVarint(out, forcedState);
            modified = true;
        }

        return modified ? out.toByteArray() : null;
    }

    private static byte[] filterIncomingMulti(byte[] data, int bodyOffset, int bodyLen) throws IOException {
        long sizeUnzipped = readVarintField(data, bodyOffset, bodyLen, 1, 0L);
        byte[] payload = readBytesField(data, bodyOffset, bodyLen, 2);
        if (payload == null || payload.length == 0) {
            return data;
        }

        byte[] unpacked = sizeUnzipped > 0 ? gunzip(payload) : payload;
        if (unpacked == null || unpacked.length < 4) {
            return data;
        }

        ByteArrayOutputStream kept = new ByteArrayOutputStream(unpacked.length);
        int pos = 0;
        boolean droppedAny = false;
        int keptCount = 0;

        while (pos + 4 <= unpacked.length) {
            int subLen = readInt32LE(unpacked, pos);
            pos += 4;
            if (subLen < 0 || pos + subLen > unpacked.length) {
                return data;
            }
            if (isSubPacketDeletedNotification(unpacked, pos, subLen)) {
                droppedAny = true;
            } else {
                writeInt32LE(kept, subLen);
                kept.write(unpacked, pos, subLen);
                keptCount++;
            }
            pos += subLen;
        }

        if (!droppedAny) {
            return data;
        }
        if (keptCount == 0) {
            return null;
        }

        byte[] newPayload = kept.toByteArray();
        ByteArrayOutputStream multiBody = new ByteArrayOutputStream(newPayload.length + 12);
        // field 2 (message_body), wire type 2 (length-delimited); size_unzipped omitted (=0, uncompressed)
        writeVarint(multiBody, (2L << 3) | 2L);
        writeVarint(multiBody, newPayload.length);
        multiBody.write(newPayload);

        byte[] newBodyBytes = multiBody.toByteArray();
        byte[] result = new byte[bodyOffset + newBodyBytes.length];
        System.arraycopy(data, 0, result, 0, bodyOffset);
        System.arraycopy(newBodyBytes, 0, result, bodyOffset, newBodyBytes.length);
        return result;
    }

    private static boolean isSubPacketDeletedNotification(byte[] buf, int offset, int len) {
        if (len < 8) {
            return false;
        }
        int rawEMsg = readInt32LE(buf, offset);
        if ((rawEMsg & PROTO_MASK) == 0) {
            return false;
        }
        int eMsg = rawEMsg & EMSG_MASK;
        if (eMsg != EMSG_SERVICE_METHOD && eMsg != EMSG_SERVICE_METHOD_SEND_TO_CLIENT) {
            return false;
        }
        int headerLen = readInt32LE(buf, offset + 4);
        if (headerLen < 0 || 8 + headerLen > len) {
            return false;
        }
        return isDeletedMessageNotification(buf, offset + 8, headerLen);
    }

    private static byte[] gunzip(byte[] compressed) throws IOException {
        try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(compressed));
             ByteArrayOutputStream bos = new ByteArrayOutputStream(compressed.length * 2)) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = gis.read(buffer)) != -1) {
                bos.write(buffer, 0, n);
            }
            return bos.toByteArray();
        }
    }

    // ---- Minimal protobuf wire primitives ----

    private static String readStringField(byte[] buf, int offset, int len, int targetField) {
        byte[] bytes = readBytesField(buf, offset, len, targetField);
        return bytes != null ? new String(bytes, StandardCharsets.UTF_8) : null;
    }

    private static byte[] readBytesField(byte[] buf, int offset, int len, int targetField) {
        int pos = offset;
        int end = offset + len;
        while (pos < end) {
            long tag = readVarint(buf, pos, end);
            if (tag < 0) return null;
            pos = nextVarintPos(buf, pos, end);
            int fieldNum = (int) (tag >>> 3);
            int wireType = (int) (tag & 0x7);

            if (wireType == 2) {
                long fieldLen = readVarint(buf, pos, end);
                if (fieldLen < 0) return null;
                pos = nextVarintPos(buf, pos, end);
                int fLen = (int) fieldLen;
                if (fLen < 0 || pos + fLen > end) return null;
                if (fieldNum == targetField) {
                    byte[] out = new byte[fLen];
                    System.arraycopy(buf, pos, out, 0, fLen);
                    return out;
                }
                pos += fLen;
            } else {
                pos = skipFieldValue(buf, pos, end, wireType);
                if (pos < 0) return null;
            }
        }
        return null;
    }

    private static long readVarintField(byte[] buf, int offset, int len, int targetField, long defaultValue) {
        int pos = offset;
        int end = offset + len;
        while (pos < end) {
            long tag = readVarint(buf, pos, end);
            if (tag < 0) return defaultValue;
            pos = nextVarintPos(buf, pos, end);
            int fieldNum = (int) (tag >>> 3);
            int wireType = (int) (tag & 0x7);

            if (wireType == 0) {
                long val = readVarint(buf, pos, end);
                if (val < 0) return defaultValue;
                pos = nextVarintPos(buf, pos, end);
                if (fieldNum == targetField) {
                    return val;
                }
            } else {
                pos = skipFieldValue(buf, pos, end, wireType);
                if (pos < 0) return defaultValue;
            }
        }
        return defaultValue;
    }

    private static int skipFieldValue(byte[] buf, int pos, int end, int wireType) {
        switch (wireType) {
            case 0:
                return nextVarintPos(buf, pos, end);
            case 1:
                return pos + 8 <= end ? pos + 8 : -1;
            case 2: {
                long l = readVarint(buf, pos, end);
                if (l < 0) return -1;
                int afterLen = nextVarintPos(buf, pos, end);
                if (afterLen < 0 || l > end - afterLen) return -1;
                return afterLen + (int) l;
            }
            case 5:
                return pos + 4 <= end ? pos + 4 : -1;
            default:
                return -1;
        }
    }

    private static long readVarint(byte[] buf, int pos, int end) {
        long result = 0L;
        int shift = 0;
        while (pos < end && shift < 64) {
            int b = buf[pos++] & 0xFF;
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return result;
            }
            shift += 7;
        }
        return -1L;
    }

    private static int nextVarintPos(byte[] buf, int pos, int end) {
        int shift = 0;
        while (pos < end && shift < 64) {
            int b = buf[pos++] & 0xFF;
            if ((b & 0x80) == 0) {
                return pos;
            }
            shift += 7;
        }
        return -1;
    }

    private static void writeVarint(ByteArrayOutputStream out, long value) {
        long v = value;
        while ((v & ~0x7FL) != 0L) {
            out.write((int) ((v & 0x7FL) | 0x80L));
            v >>>= 7;
        }
        out.write((int) v);
    }

    private static int readInt32LE(byte[] buf, int offset) {
        return (buf[offset] & 0xFF)
                | ((buf[offset + 1] & 0xFF) << 8)
                | ((buf[offset + 2] & 0xFF) << 16)
                | ((buf[offset + 3] & 0xFF) << 24);
    }

    private static void writeInt32LE(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 24) & 0xFF);
    }
}
