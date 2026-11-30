package com.example.feedchud;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

public class MainActivity extends AppCompatActivity {
    private GameRepository gameRepository;
    private ListenerRegistration playerListener;
    private FirebaseUser user;
    private TextView coinCount;
    private ImageView chud;
    private ImageView outfit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            goToTitle();
            return;
        }
        gameRepository = new GameRepository();
        coinCount = findViewById(R.id.coinCount);
        chud = findViewById(R.id.chud3);
        outfit = findViewById(R.id.equippedClothingMain);
        chud.setOnClickListener(v -> gameRepository.tapChud(user.getUid(), (success, error) -> {
            if (error != null) Toast.makeText(this, "Couldn't save the tap: " + error.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
        }));


        ImageButton btnProfile = findViewById(R.id.btnProfile);
        ImageButton btnCustomization = findViewById(R.id.btnCustomization);
        ImageButton btnFridge = findViewById(R.id.btnFridge);


        ImageButton btnMenu = findViewById(R.id.btnMenu);

        ImageView bannerHolder = findViewById(R.id.bannerHolder);
        ImageButton btnFoodBanner = findViewById(R.id.btnFoodBanner);
        ImageButton btnClothingBanner = findViewById(R.id.btnClothingBanner);
        ImageButton btnBlackjack = findViewById(R.id.btnBlackjack);

        btnMenu.setOnClickListener(v -> {
            if (bannerHolder.getVisibility() == View.GONE) {
                bannerHolder.setVisibility(View.VISIBLE);
                btnFoodBanner.setVisibility(View.VISIBLE);
                btnClothingBanner.setVisibility(View.VISIBLE);
                btnBlackjack.setVisibility(View.VISIBLE);
            } else {
                bannerHolder.setVisibility(View.GONE);
                btnFoodBanner.setVisibility(View.GONE);
                btnClothingBanner.setVisibility(View.GONE);
                btnBlackjack.setVisibility(View.GONE);
            }
        });



        // Open Food Banner
        btnFoodBanner.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FoodGachaActivity.class);
            startActivity(intent);
        });

        // Open Clothing Banner
        btnClothingBanner.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ClothingGachaActivity.class);
            startActivity(intent);
        });

        // Open Blackjack
        btnBlackjack.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, BlackjackActivity.class);
            startActivity(intent);
        });

        // Open Closet
        btnCustomization.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CustomizationActivity.class);
            startActivity(intent);
        });

        // Open Fridge
        btnFridge.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FridgeActivity.class);
            startActivity(intent);
        });

        // Open Profile
        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

    }

    @Override
    protected void onStart() {
        super.onStart();
        if (user != null && gameRepository != null) {
            gameRepository.ensureProfileAndClaimDailyLogin(user.getUid(), user.getEmail(), (rewardGranted, error) -> {
                if (isFinishing()) return;
                if (error != null) {
                    Toast.makeText(this, "Couldn't update your save: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                } else if (rewardGranted) {
                    Toast.makeText(this, "+" + GameRepository.DAILY_LOGIN_REWARD + " Chud Coins", Toast.LENGTH_SHORT).show();
                }
            });
            playerListener = gameRepository.player(user.getUid()).addSnapshotListener(this, (snapshot, error) -> {
                if (error != null) {
                    Toast.makeText(this, "Couldn't load your save: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                } else if (snapshot != null && snapshot.exists()) {
                    Long coins = snapshot.getLong("coins");
                    if (coinCount != null) coinCount.setText(String.valueOf(coins == null ? 0 : coins));
                    Long level = snapshot.getLong("level");
                    if (level != null) {
                        chud.setImageResource(ChudAppearance.drawableForLevel(level));
                        chud.setContentDescription("Chud, level " + level + ". Tap to earn a coin.");
                        String equipped = snapshot.getString("equippedClothing");
                        GachaCatalog.Item clothing = GachaCatalog.clothingItem(equipped == null ? "" : equipped);
                        if (clothing == null) outfit.setVisibility(View.GONE);
                        else {
                            outfit.setImageResource(clothing.imageForChudLevel(level));
                            outfit.setVisibility(View.VISIBLE);
                        }
                    }
                }
            });
        }
    }

    @Override
    protected void onStop() {
        if (playerListener != null) {
            playerListener.remove();
            playerListener = null;
        }
        super.onStop();
    }

    private void goToTitle() {
        Intent intent = new Intent(this, TitleActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
