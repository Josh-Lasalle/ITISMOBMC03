package com.example.feedchud;

import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

/** Places pixel-art hats and capes against Chud's level-specific 61x61 sprite. */
public final class ChudClothingRenderer {
    private static final int[] HEAD_TOP = {5, 2, 4, 7, 4};
    private static final int[] CAPE_TOP = {20, 25, 18, 24, 20};
    private static final float[] HEAD_CENTER = {30f, 29f, 30f, 30f, 29.5f};
    private static final float[] CAPE_CENTER = {30f, 30f, 30f, 30f, 30f};
    private static final float HAT_HEAD_OVERLAP = 12f;
    private static final float BURGER_HAT_EXTRA_OVERLAP = 4f;
    private static final float CAPE_SCALE = 0.78f;
    private static final float LEVEL_ZERO_CAPE_SCALE = 0.98f;
    private static final float SUSHI_HAT_RIGHT_SHIFT = 3f;

    private ChudClothingRenderer() { }

    public static boolean isCape(GachaCatalog.Item item) {
        return item != null && "wings_cape_rare".equals(item.id);
    }

    public static void show(ImageView view, ImageView chudView, GachaCatalog.Item item, long level, boolean cape) {
        int clothingResource = cape && level <= 0 && item.largeImageResource != 0
                ? item.largeImageResource : item.imageForChudLevel(level);
        view.setImageResource(clothingResource);
        view.setScaleType(ImageView.ScaleType.MATRIX);
        view.setVisibility(ImageView.VISIBLE);
        view.post(() -> {
            if (!cape) {
                ViewGroup.LayoutParams params = view.getLayoutParams();
                int expandedHeight = chudView.getHeight() + Math.round(120f * view.getResources().getDisplayMetrics().density);
                if (params.height != expandedHeight) {
                    params.height = expandedHeight;
                    view.setLayoutParams(params);
                    view.post(() -> applyMatrix(view, chudView, item, level, cape));
                    return;
                }
            }
            applyMatrix(view, chudView, item, level, cape);
        });
    }

    private static void applyMatrix(ImageView view, ImageView chudView, GachaCatalog.Item item, long level, boolean cape) {
        Drawable accessory = view.getDrawable();
        Drawable chud = ContextCompat.getDrawable(view.getContext(), ChudAppearance.drawableForLevel(level));
        if (accessory == null || chud == null || view.getWidth() == 0 || view.getHeight() == 0) return;

        float chudWidth = chud.getIntrinsicWidth();
        float chudHeight = chud.getIntrinsicHeight();
        float scale = Math.min(chudView.getWidth() / chudWidth, chudView.getHeight() / chudHeight);
        float bodyLeft = (view.getWidth() - chudView.getWidth()) / 2f
                + (chudView.getWidth() - chudWidth * scale) / 2f;
        float bodyTop = (view.getHeight() - chudView.getHeight()) / 2f
                + (chudView.getHeight() - chudHeight * scale) / 2f;
        float sourceScaleX = chudWidth / 61f;
        float sourceScaleY = chudHeight / 61f;
        float accessoryWidth = accessory.getIntrinsicWidth();
        float accessoryHeight = accessory.getIntrinsicHeight();
        int levelIndex = levelIndex(level);

        float capeScale = level <= 0 ? LEVEL_ZERO_CAPE_SCALE : CAPE_SCALE;
        float accessoryScale = cape ? scale * capeScale : scale;
        float targetCenter = (cape ? CAPE_CENTER : HEAD_CENTER)[levelIndex] * sourceScaleX;
        if (!cape && "sushi_suit_epic".equals(item.id)) targetCenter += SUSHI_HAT_RIGHT_SHIFT;
        float sourceLeft = targetCenter - accessoryWidth * (cape ? capeScale : 1f) / 2f;
        float translateY;
        if (cape) {
            translateY = bodyTop + CAPE_TOP[levelIndex] * sourceScaleY * scale;
        } else {
            float overlap = HAT_HEAD_OVERLAP
                    + ("burger_suit_legendary".equals(item.id) ? BURGER_HAT_EXTRA_OVERLAP : 0f);
            float sourceTop = (HEAD_TOP[levelIndex] + overlap) * sourceScaleY - accessoryHeight;
            translateY = bodyTop + sourceTop * scale;
        }

        Matrix matrix = new Matrix();
        matrix.setScale(accessoryScale, accessoryScale);
        matrix.postTranslate(bodyLeft + sourceLeft * scale, translateY);
        view.setImageMatrix(matrix);
    }

    private static int levelIndex(long level) {
        if (level <= 0) return 0;
        if (level >= 4) return 4;
        return (int) level;
    }
}
