package com.example.feedchud;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.ViewGroup;
import android.widget.ImageView.ScaleType;
import android.widget.FrameLayout;
import java.util.Map;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

public class CustomizationActivity extends AppCompatActivity {
    private ImageView chud;
    private ImageView outfit;
    private ImageView cape;
    private LinearLayout clothingList;
    private FirebaseUser user;
    private ListenerRegistration playerListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_customization);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;




        });

        chud = findViewById(R.id.chud3closet);
        outfit = findViewById(R.id.equippedClothingCloset);
        cape = findViewById(R.id.equippedCapeCloset);
        clothingList = findViewById(R.id.clothingInventoryList);

        ImageView closetback = findViewById(R.id.closetback);

        closetback.setOnClickListener(v -> {
            finish();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        playerListener = new GameRepository().player(user.getUid()).addSnapshotListener(this, (snapshot, error) -> {
            if (error != null) {
                Toast.makeText(this, "Couldn't load your Chud: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            } else if (snapshot != null && snapshot.exists()) {
                Long level = snapshot.getLong("level");
                long currentLevel = level == null ? 0L : level;
                chud.setImageResource(ChudAppearance.drawableForLevel(currentLevel));
                chud.setContentDescription("Your Chud, level " + currentLevel);
                String equipped = snapshot.getString("equippedClothing");
                GachaCatalog.Item wearing = GachaCatalog.clothingItem(equipped == null ? "" : equipped);
                if (wearing == null) {
                    outfit.setVisibility(ImageView.GONE);
                    cape.setVisibility(ImageView.GONE);
                } else if (ChudClothingRenderer.isCape(wearing)) {
                    outfit.setVisibility(ImageView.GONE);
                    ChudClothingRenderer.show(cape, chud, wearing, currentLevel, true);
                } else {
                    cape.setVisibility(ImageView.GONE);
                    ChudClothingRenderer.show(outfit, chud, wearing, currentLevel, false);
                }
                Object value = snapshot.get("clothingInventory");
                renderClothing(value instanceof Map ? (Map<?, ?>) value : null, currentLevel, equipped);
            }
        });
    }

    private void renderClothing(Map<?, ?> inventory, long level, String equipped) {
        clothingList.removeAllViews();
        int owned = 0;
        for (GachaCatalog.Item item : GachaCatalog.clothingItems()) {
            Object countValue = inventory == null ? null : inventory.get(item.id);
            long count = countValue instanceof Number ? ((Number) countValue).longValue() : 0;
            if (count <= 0) continue;
            LinearLayout tileRow = new LinearLayout(this);
            tileRow.setGravity(Gravity.CENTER_HORIZONTAL);
            tileRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = dp(6);
            clothingList.addView(tileRow, rowParams);

            FrameLayout tile = new FrameLayout(this);
            tile.setBackgroundResource(R.drawable.closet_clothing_background);
            tile.setContentDescription(item.name + ", owned " + count + (item.id.equals(equipped) ? ", equipped" : ", tap to equip"));
            tile.setClickable(true);
            tile.setFocusable(true);
            ImageView image = new ImageView(this);
            image.setImageResource(item.imageForChudLevel(level));
            image.setScaleType(ScaleType.FIT_CENTER);
            FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(dp(62), dp(62), Gravity.CENTER);
            tile.addView(image, imageParams);
            tile.setOnClickListener(v -> equip(item.id.equals(equipped) ? "" : item.id));
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(dp(80), dp(80));
            tileParams.setMargins(dp(4), dp(2), dp(4), dp(2));
            tileRow.addView(tile, tileParams);
            owned++;
        }
        if (owned == 0) {
            TextView empty = new TextView(this);
            empty.setText("No outfits yet. Visit Clothing Gacha to find clothes for Chud.");
            empty.setTextColor(Color.DKGRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(8), dp(12), dp(8), dp(12));
            clothingList.addView(empty);
        }
    }

    private void equip(String id) {
        if (user == null) return;
        new GameRepository().equipClothing(user.getUid(), id, error -> {
            if (!isFinishing() && error != null) Toast.makeText(this, "Couldn't equip clothing: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    @Override
    protected void onStop() {
        if (playerListener != null) {
            playerListener.remove();
            playerListener = null;
        }
        super.onStop();
    }
}
