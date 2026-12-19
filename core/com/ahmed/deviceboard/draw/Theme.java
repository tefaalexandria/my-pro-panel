package com.ahmed.deviceboard.draw;

public class Theme {
    public static final int BG        = 0xFF07070B;
    public static final int CARD      = 0xFF12121A;
    public static final int CARD_HI   = 0xFF1B1B26;
    public static final int EDGE      = 0xFF262636;
    public static final int TRACK     = 0xFF2A2A38;
    public static final int TXT       = 0xFFFFFFFF;
    public static final int LABEL     = 0xFF9E9EA7;
    public static final int DIM       = 0xFF6E6E78;
    public static final int GREEN     = 0xFF3DDC6B;
    public static final int GREEN_DK  = 0xFF1E7A3C;
    public static final int ORANGE    = 0xFFFF9F0A;
    public static final int BLUE      = 0xFF2F80ED;
    public static final int RED       = 0xFFFF453A;
    public static final int CYAN      = 0xFF32D0D0;

    // one neon accent per card
    public static final int CPU       = 0xFFB15CFF, CPU_HI = 0xFFDCAEFF;
    public static final int RAM       = 0xFF3D9BFF, RAM_HI = 0xFF9ACAFF;
    public static final int BATT      = 0xFF3DDC6B, BATT_HI = 0xFF9CF0B4;
    public static final int STOR      = 0xFF35E0E0, STOR_HI = 0xFFA6F4F4;
    public static final int NET       = 0xFFE040FB, NET_HI = 0xFF3D9BFF;
    public static final int STEPS     = 0xFF2ED9B5, STEPS_HI = 0xFF9CF0E0;

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }
}
