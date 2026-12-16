package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

/** Device-local cosmetics. Never reads or changes Telegram Premium or Stars state. */
public final class TelegaLocalStyle {
    public static final int GOLD = 0;
    public static final int AURORA = 1;
    private static volatile int mode = -1;
    private static final String MODE_KEY = "profile_frame_style";

    private TelegaLocalStyle() {}

    // Positive values are enabled, negative values retain the choice while disabled.
    private static int mode(Context context) {
        int value = mode;
        if (value == -1) {
            value = prefs(context).getInt(MODE_KEY, -2);
            if (value != 2 && value != 3 && value != -2 && value != -3) value = -2;
            mode = value;
        }
        return value;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("telega_local_style", Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return mode(context) > 0;
    }

    public static int getStyle(Context context) {
        return Math.abs(mode(context)) - 2;
    }

    public static void set(Context context, boolean enabled, int style) {
        int value = style == AURORA ? 3 : 2;
        mode = enabled ? value : -value;
        prefs(context).edit().putInt(MODE_KEY, mode).apply();
    }
}
