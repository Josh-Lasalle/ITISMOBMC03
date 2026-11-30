package com.example.feedchud;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView.ScaleType;
import android.graphics.Typeface;
import android.content.res.ColorStateList;
import com.google.android.material.card.MaterialCardView;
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
    private TextView chudLevel;
    private ImageView outfit;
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
        chudLevel = findViewById(R.id.chudLevel);
        outfit = findViewById(R.id.equippedClothingCloset);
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
                chudLevel.setText("Level " + currentLevel);
                String equipped = snapshot.getString("equippedClothing");
                GachaCatalog.Item wearing = GachaCatalog.clothingItem(equipped == null ? "" : equipped);
                if (wearing == null) outfit.setVisibility(ImageView.GONE);
                else {
                    outfit.setImageResource(wearing.imageForChudLevel(currentLevel));
                    outfit.setVisibility(ImageView.VISIBLE);
                }
                Object value = snapshot.get("clothingInventory");
                renderClothing(value instanceof Map ? (Map<?, ?>) value : null, currentLevel, equipped);
            }
        });
    }

    private void renderClothing(Map<?, ?> inventory, long level, String equipped) {
        clothingList.removeAllViews();
        Button remove = new Button(this);
        remove.setText("Remove outfit");
        remove.setOnClickListener(v -> equip(""));
        clothingList.addView(remove, new LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT));
        int owned = 0;
        for (GachaCatalog.Item item : GachaCatalog.clothingItems()) {
            Object countValue = inventory == null ? null : inventory.get(item.id);
            long count = countValue instanceof Number ? ((Number) countValue).longValue() : 0;
            if (count <= 0) continue;
            owned++;
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(106));
            cp.bottomMargin = dp(8);
            card.setLayoutParams(cp);
            card.setRadius(dp(10));
            card.setCardBackgroundColor(Color.WHITE);
            card.setStrokeWidth(dp(1));
            card.setStrokeColor(Color.rgb(205, 190, 164));
            card.setClickable(true);
            card.setFocusable(true);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(6), dp(5), dp(6), dp(5));
            ImageView image = new ImageView(this);
            image.setImageResource(item.imageForChudLevel(level));
            image.setScaleType(ScaleType.FIT_CENTER);
            row.addView(image, new LinearLayout.LayoutParams(dp(76), dp(86)));
            TextView label = new TextView(this);
            label.setText(item.name + "\nOwned: " + count + (item.id.equals(equipped) ? "\nWearing" : "\nTap to wear"));
            label.setTextSize(13);
            label.setTextColor(Color.BLACK);
            label.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this, R.font.silkscreen_regular), Typeface.BOLD);
            label.setPadding(dp(5), 0, 0, 0);
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            card.addView(row);
            card.setOnClickListener(v -> equip(item.id));
            clothingList.addView(card);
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
