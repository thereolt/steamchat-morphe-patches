package app.rein.steamchat.extension;

import android.app.Activity;
import android.content.Context;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;

/**
 * Activity, Application, Window, and FileProvider helpers patched at build time.
 */
@SuppressWarnings("unused")
public final class WindowTweaksPatch {
    private WindowTweaksPatch() {
    }

    public static boolean keepScreenAwake() {
        return false;
    }

    public static boolean unlockScreenshots() {
        return false;
    }

    public static boolean applyAmoledBars() {
        return false;
    }

    public static boolean enableWebViewDebugging() {
        return false;
    }

    public static void onActivityCreate(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            if (keepScreenAwake()) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            if (unlockScreenshots()) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
            if (applyAmoledBars()) {
                int base = AmoledThemePatch.baseColor();
                window.setStatusBarColor(base);
                window.setNavigationBarColor(base);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void onApplicationCreate() {
        try {
            if (enableWebViewDebugging()) {
                WebView.setWebContentsDebuggingEnabled(true);
            }
        } catch (Throwable ignored) {
        }
    }

    public static String getFileProviderAuthority(Context context) {
        if (context == null) {
            return "com.valvesoftware.android.steam.friendsui.provider";
        }
        return context.getPackageName() + ".provider";
    }
}
