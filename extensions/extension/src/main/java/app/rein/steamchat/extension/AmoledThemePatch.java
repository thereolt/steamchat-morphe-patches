package app.rein.steamchat.extension;

import android.graphics.Color;

/**
 * Remaps Steam Chat's dark grey React Native surfaces and status bar onto a true AMOLED black
 * elevation ladder while preserving alpha transparency and saturated accent/status colors.
 */
@SuppressWarnings("unused")
public final class AmoledThemePatch {
    private AmoledThemePatch() {
    }

    /**
     * Overridden by the AMOLED black theme patch if the user configures a custom hex base color.
     */
    public static int baseColor() {
        return 0xFF000000;
    }

    public static Integer remapBackgroundColor(Integer color) {
        if (color == null) {
            return null;
        }
        int argb = color;
        int remapped = remapArgb(argb);
        return remapped == argb ? color : Integer.valueOf(remapped);
    }

    public static double remapStatusBarColor(double colorDouble) {
        int argb = (int) colorDouble;
        return remapArgb(argb);
    }

    public static int remapArgb(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) {
            return argb;
        }

        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        int delta = max - min;

        // Only remap dark neutral / cool-slate backgrounds (Steam Chat uses #111318 .. #3C3F49).
        // Preserve bright surfaces and saturated colors (online blue, in-game green, badges, errors).
        if (max > 76 || delta > 22) {
            return argb;
        }

        int base = baseColor();
        int br = Color.red(base);
        int bg = Color.green(base);
        int bb = Color.blue(base);

        int lift;
        if (max <= 40) {
            // Canvas & primary chrome (#111318, #121317, #1B1C20, #1F2127) -> pure base (#000000)
            lift = 0;
        } else if (max <= 52) {
            // Secondary cards / message rows / headers (#212530, #23252A, #292C34, #2A2C34)
            lift = 10;
        } else {
            // Elevated inputs / chips / dividers (#30333A, #3C3F49)
            lift = 20;
        }

        int nr = Math.min(255, br + lift);
        int ng = Math.min(255, bg + lift);
        int nb = Math.min(255, bb + lift);
        return (alpha << 24) | (nr << 16) | (ng << 8) | nb;
    }
}
