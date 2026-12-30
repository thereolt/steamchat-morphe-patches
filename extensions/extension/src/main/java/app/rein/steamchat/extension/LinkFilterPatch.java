package app.rein.steamchat.extension;

import android.net.Uri;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Unwraps Steam linkfilter interstitial URLs and optionally strips tracking query parameters.
 */
@SuppressWarnings("unused")
public final class LinkFilterPatch {
    private static final Set<String> TRACKING_PARAMS = new HashSet<>(Arrays.asList(
            "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid",
            "mc_cid", "mc_eid", "igshid", "igsh", "si", "ref_src", "ref_url",
            "spm", "_ga", "_gl", "yclid", "wickedid", "oly_anon_id", "oly_enc_id",
            "vero_id", "mkt_tok", "trk", "scid", "hsctatracking"
    ));

    private LinkFilterPatch() {
    }

    public static boolean stripTrackingParams() {
        return true;
    }

    public static String sanitizeUrl(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        try {
            String current = unwrapSteamLinkFilter(url);
            if (stripTrackingParams()) {
                current = removeTrackingParameters(current);
            }
            return current;
        } catch (Throwable ignored) {
            return url;
        }
    }

    private static String unwrapSteamLinkFilter(String url) {
        String current = url;
        // Guard against nested linkfilter redirects (max 3 hops).
        for (int i = 0; i < 3; i++) {
            Uri uri = Uri.parse(current);
            String host = uri.getHost();
            String path = uri.getPath();
            if (host == null || path == null) {
                break;
            }
            String lowerHost = host.toLowerCase(Locale.US);
            String lowerPath = path.toLowerCase(Locale.US);
            boolean isSteamHost = lowerHost.equals("steamcommunity.com")
                    || lowerHost.endsWith(".steamcommunity.com")
                    || lowerHost.equals("steam-chat.com")
                    || lowerHost.equals("store.steampowered.com");
            if (!isSteamHost || !lowerPath.startsWith("/linkfilter")) {
                break;
            }

            String target = uri.getQueryParameter("u");
            if (target == null || target.isEmpty()) {
                target = uri.getQueryParameter("url");
            }
            if (target == null || target.isEmpty()) {
                break;
            }
            if (target.startsWith("http://") || target.startsWith("https://")) {
                current = target;
            } else {
                break;
            }
        }
        return current;
    }

    private static String removeTrackingParameters(String url) {
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            return url;
        }
        Set<String> names = uri.getQueryParameterNames();
        if (names == null || names.isEmpty()) {
            return url;
        }

        boolean changed = false;
        Uri.Builder builder = uri.buildUpon().clearQuery();
        for (String name : names) {
            if (isTrackingParam(name)) {
                changed = true;
                continue;
            }
            List<String> values = uri.getQueryParameters(name);
            for (String value : values) {
                builder.appendQueryParameter(name, value);
            }
        }
        return changed ? builder.build().toString() : url;
    }

    private static boolean isTrackingParam(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.US);
        return lower.startsWith("utm_") || TRACKING_PARAMS.contains(lower);
    }
}
