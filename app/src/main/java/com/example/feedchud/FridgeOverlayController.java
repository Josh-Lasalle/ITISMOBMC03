package com.example.feedchud;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.card.MaterialCardView;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Keeps the fridge screen and the home screen in one view tree for continuous feeding drags. */
public final class FridgeOverlayController {
    private final Activity activity;
    private final View overlay;
    private final ConstraintLayout mainRoot;
    private final ImageView chud;
    private final GameRepository repository;
    private final String uid;
    private final Runnable onFed;
    private final LinearLayout inventoryList;
    private final TextView levelText;
    private final int touchSlop;
    private final Set<String> feedingItems = new HashSet<>();

    private Map<?, ?> inventory;
    private long level;
    private long growthPoints;
    private GachaCatalog.Item draggingItem;
    private ImageView dragPreview;
    private float downRawX;
    private float downRawY;
    private boolean dragStarted;

    public FridgeOverlayController(Activity activity, View overlay, View mainRoot, ImageView chud,
                                   GameRepository repository, String uid, Runnable onFed) {
        this.activity = activity;
        this.overlay = overlay;
        this.mainRoot = (ConstraintLayout) mainRoot;
        this.chud = chud;
        this.repository = repository;
        this.uid = uid;
        this.onFed = onFed;
        this.inventoryList = overlay.findViewById(R.id.foodInventoryList);
        this.levelText = overlay.findViewById(R.id.fridgeLevel);
        this.touchSlop = ViewConfiguration.get(activity).getScaledTouchSlop();
        View backButton = overlay.findViewById(R.id.fridgeback);
        backButton.setClickable(true);
        backButton.setFocusable(true);
        backButton.bringToFront();
        backButton.setOnClickListener(view -> {
            view.setPressed(true);
            view.postDelayed(() -> {
                view.setPressed(false);
                close();
            }, 90L);
        });
        // Chud is visible on the home scene underneath the fridge overlay.
        overlay.findViewById(R.id.feedTarget).setVisibility(View.GONE);
    }

    public void show() {
        overlay.setAlpha(1f);
        overlay.setVisibility(View.VISIBLE);
        renderInventory();
    }

    public void close() {
        clearDrag(false);
        overlay.setAlpha(1f);
        overlay.setVisibility(View.GONE);
    }

    public boolean isVisible() {
        return overlay.getVisibility() == View.VISIBLE;
    }

    public void update(long level, long growthPoints, Map<?, ?> inventory) {
        this.level = Math.max(0L, Math.min(level, GachaCatalog.MAX_CHUD_LEVEL));
        this.growthPoints = growthPoints;
        this.inventory = inventory;
        levelText.setText("Chud level: " + this.level + "  ·  Growth " + growthPoints + "/" + GachaCatalog.GROWTH_POINTS_PER_LEVEL);
        if (overlay.getVisibility() == View.VISIBLE && draggingItem == null) renderInventory();
    }

    private void renderInventory() {
        inventoryList.removeAllViews();
        int visibleItems = 0;
        for (GachaCatalog.Item item : GachaCatalog.foodItems()) {
            Object countValue = inventory == null ? null : inventory.get(item.id);
            long count = countValue instanceof Number ? ((Number) countValue).longValue() : 0L;
            if ("golden_sushi_legendary".equals(item.id) && inventory != null) {
                Object legacy = inventory.get("starlight_sushi_mythic");
                if (legacy instanceof Number) count += ((Number) legacy).longValue();
            }
            if (count <= 0) continue;
            visibleItems++;
            inventoryList.addView(createFoodRow(item, count));
        }

        if (visibleItems == 0) {
            MaterialCardView emptyCard = new MaterialCardView(activity);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.topMargin = dp(120);
            cardParams.leftMargin = dp(8);
            cardParams.rightMargin = dp(8);
            emptyCard.setLayoutParams(cardParams);
            emptyCard.setRadius(dp(12));
            emptyCard.setCardElevation(dp(2));
            emptyCard.setCardBackgroundColor(Color.WHITE);
            emptyCard.setStrokeWidth(dp(1));
            emptyCard.setStrokeColor(Color.rgb(205, 190, 164));

            TextView emptyMessage = new TextView(activity);
            emptyMessage.setText("Your fridge is empty. Pull food from the Food Gacha first.");
            emptyMessage.setTextColor(Color.DKGRAY);
            emptyMessage.setTextSize(14f);
            emptyMessage.setGravity(Gravity.CENTER);
            emptyMessage.setPadding(dp(16), dp(16), dp(16), dp(16));
            emptyCard.addView(emptyMessage);
            inventoryList.addView(emptyCard);
        }
    }

    private MaterialCardView createFoodRow(GachaCatalog.Item item, long count) {
        MaterialCardView card = new MaterialCardView(activity);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);
        card.setRadius(dp(12));
        card.setCardElevation(dp(2));
        card.setCardBackgroundColor(Color.WHITE);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.rgb(205, 190, 164));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));

        ImageView image = new ImageView(activity);
        image.setImageResource(item.imageResource);
        image.setContentDescription("Drag " + item.name + " to Chud");
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(image, new LinearLayout.LayoutParams(dp(58), dp(58)));

        LinearLayout details = new LinearLayout(activity);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(8), 0, dp(4), 0);
        row.addView(details, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(activity);
        name.setText(item.name);
        name.setTextColor(Color.BLACK);
        name.setTextSize(16f);
        name.setTypeface(ResourcesCompat.getFont(activity, R.font.silkscreen_regular), android.graphics.Typeface.BOLD);
        details.addView(name);

        TextView quantity = new TextView(activity);
        quantity.setText("Owned: " + count + "  ·  " + GachaCatalog.rarityName(item.rarity)
                + "  ·  +" + item.foodGrowthPoints + " growth");
        quantity.setTextColor(Color.DKGRAY);
        quantity.setTextSize(12f);
        details.addView(quantity);

        card.addView(row);
        image.setOnTouchListener((view, event) -> handleFoodTouch(view, event, item));
        return card;
    }

    private boolean handleFoodTouch(View source, MotionEvent event, GachaCatalog.Item item) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (level >= GachaCatalog.MAX_CHUD_LEVEL) {
                    Toast.makeText(activity, "Chud is already at max level.", Toast.LENGTH_SHORT).show();
                    return true;
                }
                draggingItem = item;
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                dragStarted = false;
                source.getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (draggingItem == null) return true;
                float dx = event.getRawX() - downRawX;
                float dy = event.getRawY() - downRawY;
                if (!dragStarted && dx * dx + dy * dy >= touchSlop * touchSlop) {
                    dragStarted = true;
                    showDragPreview(item);
                    // Keep this view attached and touchable; alpha reveals the live MainActivity below it.
                    overlay.setAlpha(0f);
                }
                if (dragStarted) moveDragPreview(event.getRawX(), event.getRawY());
                return true;
            case MotionEvent.ACTION_UP:
                if (dragStarted) {
                    Rect chudBounds = new Rect();
                    chud.getGlobalVisibleRect(chudBounds);
                    boolean droppedOnChud = chudBounds.contains(Math.round(event.getRawX()), Math.round(event.getRawY()));
                    GachaCatalog.Item droppedItem = draggingItem;
                    clearDrag(droppedOnChud);
                    if (droppedOnChud && droppedItem != null) feed(droppedItem);
                } else if (draggingItem != null) {
                    confirmFeed(item);
                    draggingItem = null;
                }
                source.getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                clearDrag(false);
                source.getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return true;
        }
    }

    private void showDragPreview(GachaCatalog.Item item) {
        dragPreview = new ImageView(activity);
        dragPreview.setImageResource(item.imageResource);
        dragPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        dragPreview.setAlpha(0.96f);
        dragPreview.setElevation(dp(24));
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(dp(64), dp(64));
        params.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        mainRoot.addView(dragPreview, params);
        moveDragPreview(downRawX, downRawY);
    }

    private void moveDragPreview(float rawX, float rawY) {
        if (dragPreview == null) return;
        int[] rootLocation = new int[2];
        mainRoot.getLocationOnScreen(rootLocation);
        dragPreview.setX(rawX - rootLocation[0] - dp(32));
        dragPreview.setY(rawY - rootLocation[1] - dp(32));
    }

    private void clearDrag(boolean fed) {
        if (dragPreview != null) {
            mainRoot.removeView(dragPreview);
            dragPreview = null;
        }
        dragStarted = false;
        draggingItem = null;
        overlay.setAlpha(1f);
        if (fed) overlay.setVisibility(View.GONE);
    }

    private void confirmFeed(GachaCatalog.Item item) {
        new androidx.appcompat.app.AlertDialog.Builder(activity)
                .setTitle("Feed")
                .setMessage("Feed " + item.name + " to Chud? It gives " + item.foodGrowthPoints
                        + " growth points. Chud needs "
                        + Math.max(0, GachaCatalog.GROWTH_POINTS_PER_LEVEL - growthPoints) + " more to level up.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Feed", (dialog, which) -> feed(item))
                .show();
    }

    private void feed(GachaCatalog.Item item) {
        if (feedingItems.contains(item.id)) return;
        feedingItems.add(item.id);
        repository.feedFood(uid, item.id, (newLevel, newGrowthPoints, levelsGained, error) -> {
            feedingItems.remove(item.id);
            if (activity.isFinishing()) return;
            if (error != null) {
                Toast.makeText(activity, error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            } else {
                overlay.setAlpha(1f);
                overlay.setVisibility(View.GONE);
                onFed.run();
                if (levelsGained > 0) {
                    Toast.makeText(activity, "Chud leveled up " + levelsGained + " time(s)! Level " + newLevel,
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(activity, "Fed " + item.name + ". Growth: " + newGrowthPoints + "/"
                            + GachaCatalog.GROWTH_POINTS_PER_LEVEL, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
