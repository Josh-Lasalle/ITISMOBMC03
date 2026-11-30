package com.example.feedchud;

/** Maps saved Chud levels directly to the matching body sprite. */
public final class ChudAppearance {
    private ChudAppearance() { }

    public static int drawableForLevel(long level) {
        if (level <= 0) return R.drawable.chud_1;
        if (level == 1) return R.drawable.chud_2;
        if (level == 2) return R.drawable.chud_3;
        if (level == 3) return R.drawable.chud_4;
        return R.drawable.chud_5;
    }
}
