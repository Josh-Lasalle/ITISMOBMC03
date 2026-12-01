package com.example.feedchud;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.List;

/** Shows rarity-colored closed trays before opening and revealing each pull. */
public final class GachaRevealDialog {
    private static final long CLOSED_TRAY_MS = 650L;
    private static final long BETWEEN_REVEALS_MS = 1050L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    public void show(Activity activity, List<GachaCatalog.Item> items, GachaCatalog.Banner banner, long chudLevel) {
        View content = LayoutInflater.from(activity).inflate(R.layout.dialog_gacha_reveal, null, false);
        TextView progress = content.findViewById(R.id.revealProgress);
        ImageView tray = content.findViewById(R.id.revealTray);
        ImageView itemImage = content.findViewById(R.id.revealItemImage);
        TextView itemName = content.findViewById(R.id.revealItemName);
        TextView rarity = content.findViewById(R.id.revealRarity);
        String title = banner == GachaCatalog.Banner.FOOD ? "Food Pull Results" : "Clothing Pull Results";

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(content)
                .setCancelable(true)
                .create();
        dialog.setOnDismissListener(ignored -> handler.removeCallbacksAndMessages(null));
        dialog.show();
        revealAt(activity, dialog, items, 0, chudLevel, progress, tray, itemImage, itemName, rarity);
    }

    private void revealAt(Activity activity, AlertDialog dialog, List<GachaCatalog.Item> items, int index, long chudLevel,
                          TextView progress, ImageView tray, ImageView itemImage,
                          TextView itemName, TextView rarity) {
        if (activity.isFinishing() || !dialog.isShowing()) return;
        if (index >= items.size()) {
            progress.setText("All items revealed!");
            handler.postDelayed(dialog::dismiss, BETWEEN_REVEALS_MS);
            return;
        }

        GachaCatalog.Item item = items.get(index);
        progress.setText("Tray " + (index + 1) + " of " + items.size());
        tray.setImageResource(GachaCatalog.closedTray(item.rarity));
        tray.setContentDescription("Closed " + GachaCatalog.rarityName(item.rarity) + " tray");
        tray.setRotationY(0f);
        tray.setScaleX(0.75f);
        tray.setScaleY(0.75f);
        tray.setAlpha(0f);
        tray.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220L).start();
        itemImage.setVisibility(View.INVISIBLE);
        itemName.setVisibility(View.INVISIBLE);
        rarity.setVisibility(View.INVISIBLE);

        handler.postDelayed(() -> openTray(activity, dialog, items, index, chudLevel, progress, tray,
                itemImage, itemName, rarity), CLOSED_TRAY_MS);
    }

    private void openTray(Activity activity, AlertDialog dialog, List<GachaCatalog.Item> items, int index, long chudLevel,
                          TextView progress, ImageView tray, ImageView itemImage,
                          TextView itemName, TextView rarity) {
        if (activity.isFinishing() || !dialog.isShowing()) return;
        GachaCatalog.Item item = items.get(index);
        tray.animate().rotationY(90f).setDuration(160L).withEndAction(() -> {
            if (activity.isFinishing() || !dialog.isShowing()) return;
            tray.setImageResource(GachaCatalog.openedTray(item.rarity));
            tray.setContentDescription("Opened " + GachaCatalog.rarityName(item.rarity) + " tray");
            tray.setRotationY(-90f);
            tray.animate().rotationY(0f).setDuration(160L).start();

            itemImage.setImageResource(item.imageForChudLevel(chudLevel));
            itemImage.setAlpha(0f);
            itemImage.setScaleX(0.45f);
            itemImage.setScaleY(0.45f);
            itemImage.setTranslationY(35f);
            itemImage.setVisibility(View.VISIBLE);
            itemImage.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(320L).start();

            itemName.setText(item.name);
            itemName.setVisibility(View.VISIBLE);
            rarity.setText(GachaCatalog.rarityName(item.rarity));
            rarity.setTextColor(GachaCatalog.rarityColor(item.rarity));
            rarity.setVisibility(View.VISIBLE);

            handler.postDelayed(() -> revealAt(activity, dialog, items, index + 1, chudLevel, progress,
                    tray, itemImage, itemName, rarity), BETWEEN_REVEALS_MS);
        }).start();
    }
}
