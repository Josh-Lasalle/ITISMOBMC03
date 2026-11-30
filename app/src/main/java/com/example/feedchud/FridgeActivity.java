package com.example.feedchud;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FridgeActivity extends AppCompatActivity {
    private GameRepository repository;
    private ListenerRegistration playerListener;
    private FirebaseUser user;
    private LinearLayout foodInventoryList;
    private TextView fridgeLevel;
    private final Set<String> feedingItems = new HashSet<>();
    private long currentLevel;
    private long currentGrowthPoints;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_fridge);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.fridgeback).setOnClickListener(view -> finish());
        foodInventoryList = findViewById(R.id.foodInventoryList);
        fridgeLevel = findViewById(R.id.fridgeLevel);
        repository = new GameRepository();
    }

    @Override
    protected void onStart() {
        super.onStart();
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        playerListener = repository.player(user.getUid()).addSnapshotListener(this, (snapshot, error) -> {
            if (error != null) {
                Toast.makeText(this, "Couldn't load your fridge: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            if (snapshot == null || !snapshot.exists()) return;

            Long level = snapshot.getLong("level");
            currentLevel = level == null ? 0L : level;
            Long points = snapshot.getLong("growthPoints");
            currentGrowthPoints = points == null ? 0L : points;
            fridgeLevel.setText("Chud level: " + currentLevel + "  ·  Growth " + currentGrowthPoints + "/" + GachaCatalog.GROWTH_POINTS_PER_LEVEL);
            Object inventoryValue = snapshot.get("foodInventory");
            Map<?, ?> inventory = inventoryValue instanceof Map ? (Map<?, ?>) inventoryValue : null;
            renderFoodInventory(inventory);
        });
    }

    @Override
    protected void onStop() {
        if (playerListener != null) {
            playerListener.remove();
            playerListener = null;
        }
        super.onStop();
    }

    private void renderFoodInventory(Map<?, ?> inventory) {
        foodInventoryList.removeAllViews();
        int visibleItems = 0;
        for (GachaCatalog.Item item : GachaCatalog.foodItems()) {
            Object countValue = inventory == null ? null : inventory.get(item.id);
            long count = countValue instanceof Number ? ((Number) countValue).longValue() : 0L;
            if (item.id.equals("golden_sushi_legendary") && inventory != null) {
                Object legacy = inventory.get("starlight_sushi_mythic");
                if (legacy instanceof Number) count += ((Number) legacy).longValue();
            }
            if (count <= 0) continue;
            visibleItems++;
            foodInventoryList.addView(createFoodRow(item, count));
        }

        if (visibleItems == 0) {
            TextView emptyMessage = new TextView(this);
            emptyMessage.setText("Your fridge is empty. Pull food from the Food Gacha first.");
            emptyMessage.setTextColor(Color.DKGRAY);
            emptyMessage.setTextSize(17f);
            emptyMessage.setGravity(Gravity.CENTER);
            emptyMessage.setPadding(dp(20), dp(28), dp(20), dp(28));
            foodInventoryList.addView(emptyMessage);
        }
    }

    private MaterialCardView createFoodRow(GachaCatalog.Item item, long count) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);
        card.setRadius(dp(12));
        card.setCardElevation(dp(2));
        card.setCardBackgroundColor(Color.WHITE);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.rgb(205, 190, 164));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));

        ImageView image = new ImageView(this);
        image.setImageResource(item.imageResource);
        image.setContentDescription(item.name);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(image, new LinearLayout.LayoutParams(dp(58), dp(58)));

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(8), 0, dp(4), 0);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(details, detailsParams);

        TextView name = new TextView(this);
        name.setText(item.name);
        name.setTextColor(Color.BLACK);
        name.setTextSize(16f);
        name.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this, R.font.silkscreen_regular), android.graphics.Typeface.BOLD);
        details.addView(name);

        TextView quantity = new TextView(this);
        quantity.setText("Owned: " + count + "  ·  " + GachaCatalog.rarityName(item.rarity) + "  ·  +" + item.foodGrowthPoints + " growth");
        quantity.setTextColor(Color.DKGRAY);
        quantity.setTextSize(12f);
        details.addView(quantity);

        card.addView(row);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(view -> confirmFeed(item));
        return card;
    }

    private void confirmFeed(GachaCatalog.Item item) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Feed")
                .setMessage("Feed " + item.name + " to Chud? It gives " + item.foodGrowthPoints + " growth points. Chud needs "
                        + Math.max(0, GachaCatalog.GROWTH_POINTS_PER_LEVEL - currentGrowthPoints) + " more to level up.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Feed", (dialog, which) -> feed(item))
                .show();
    }

    private void feed(GachaCatalog.Item item) {
        if (user == null || feedingItems.contains(item.id)) return;
        feedingItems.add(item.id);
        repository.feedFood(user.getUid(), item.id, (newLevel, growthPoints, levelsGained, error) -> {
            feedingItems.remove(item.id);
            if (isFinishing()) return;
            if (error != null) {
                Toast.makeText(this, error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            } else if (levelsGained > 0) {
                Toast.makeText(this, "Chud leveled up " + levelsGained + " time(s)! Level " + newLevel, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Fed " + item.name + ". Growth: " + growthPoints + "/" + GachaCatalog.GROWTH_POINTS_PER_LEVEL, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
