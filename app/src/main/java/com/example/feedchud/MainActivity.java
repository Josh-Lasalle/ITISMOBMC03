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

import java.util.concurrent.ThreadLocalRandom;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private GameRepository gameRepository;
    private ListenerRegistration playerListener;
    private FirebaseUser user;
    private TextView coinCount;
    private TextView homeLevel;
    private View tapCoinReward;
    private TextView chudReaction;
    private TextView homeUsername;
    private ImageView chud;
    private ImageView outfit;
    private ImageView cape;
    private FridgeOverlayController fridgeOverlayController;
    private int reactionSequence;

    private static final String[] CHUD_REACTIONS = {
            "That tickles!", "Hey, I'm trying to nap!", "Stop touching me!", "Boop!",
            "I felt that!", "Careful, that's my tickle spot!", "Again? Hehe!",
            "You found my button!", "A little to the left!", "I'm not a doorbell!",
            "Heehee, that tickles!", "Tap gently, please!"
    };
    private static final String[] FEED_REACTIONS = {
            "Yum!", "Thanks for the snack!", "That was tasty!", "Mmm, delicious!",
            "I needed that!", "More, please!", "Nom nom nom!", "You're the best!"
    };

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
        homeLevel = findViewById(R.id.homeLevel);
        tapCoinReward = findViewById(R.id.tapCoinReward);
        chudReaction = findViewById(R.id.chudReaction);
        homeUsername = findViewById(R.id.homeUsername);
        homeUsername.setText(usernameFallback(user));
        chud = findViewById(R.id.chud3);
        outfit = findViewById(R.id.equippedClothingMain);
        cape = findViewById(R.id.equippedCapeMain);
        fridgeOverlayController = new FridgeOverlayController(
                this, findViewById(R.id.fridgeOverlay), findViewById(R.id.main), chud, gameRepository,
                user.getUid(), this::showFeedReaction);
        chud.setOnClickListener(v -> gameRepository.tapChud(user.getUid(), (success, error) -> {
            if (error != null) Toast.makeText(this, "Couldn't save the tap: " + error.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
            else if (success) {
                showTapCoinReward();
                maybeShowChudReaction();
            }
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
        btnFridge.setOnClickListener(v -> fridgeOverlayController.show());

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
                    String username = snapshot.getString("username");
                    if (username == null || username.trim().isEmpty()) username = usernameFallback(user);
                    homeUsername.setText(username);
                    findViewById(R.id.btnProfile).setContentDescription("Profile: " + username);
                    Long coins = snapshot.getLong("coins");
                    if (coinCount != null) coinCount.setText(String.valueOf(coins == null ? 0 : coins));
                    Long savedLevel = snapshot.getLong("level");
                    Long level = savedLevel == null ? null : Math.min(savedLevel, GachaCatalog.MAX_CHUD_LEVEL);
                    Long growthPoints = snapshot.getLong("growthPoints");
                    Object foodInventory = snapshot.get("foodInventory");
                    fridgeOverlayController.update(level == null ? 0L : level,
                            growthPoints == null ? 0L : growthPoints,
                            foodInventory instanceof Map ? (Map<?, ?>) foodInventory : null);
                    if (level != null) {
                        homeLevel.setText("LV " + level);
                        chud.setImageResource(ChudAppearance.drawableForLevel(level));
                        chud.setContentDescription("Chud, level " + level + ". Tap to earn a coin.");
                        String equipped = snapshot.getString("equippedClothing");
                        GachaCatalog.Item clothing = GachaCatalog.clothingItem(equipped == null ? "" : equipped);
                        if (clothing == null) {
                            outfit.setVisibility(View.GONE);
                            cape.setVisibility(View.GONE);
                        } else if (ChudClothingRenderer.isCape(clothing)) {
                            outfit.setVisibility(View.GONE);
                            ChudClothingRenderer.show(cape, chud, clothing, level, true);
                        } else {
                            cape.setVisibility(View.GONE);
                            ChudClothingRenderer.show(outfit, chud, clothing, level, false);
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

    @Override
    public void onBackPressed() {
        if (fridgeOverlayController != null && fridgeOverlayController.isVisible()) {
            fridgeOverlayController.close();
            return;
        }
        super.onBackPressed();
    }

    private void goToTitle() {
        Intent intent = new Intent(this, TitleActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private String usernameFallback(FirebaseUser currentUser) {
        if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().trim().isEmpty()) {
            return currentUser.getDisplayName().trim();
        }
        String email = currentUser.getEmail();
        if (email != null && email.contains("@")) return email.substring(0, email.indexOf('@'));
        return "Player";
    }

    private void showTapCoinReward() {
        tapCoinReward.animate().cancel();
        tapCoinReward.setVisibility(View.VISIBLE);
        tapCoinReward.setAlpha(1f);
        tapCoinReward.setTranslationY(0f);
        tapCoinReward.animate()
                .translationY(-dp(64))
                .alpha(0f)
                .setDuration(750L)
                .withEndAction(() -> tapCoinReward.setVisibility(View.GONE))
                .start();
    }

    private void maybeShowChudReaction() {
        if (ThreadLocalRandom.current().nextInt(100) >= 20) return;
        String reaction = CHUD_REACTIONS[ThreadLocalRandom.current().nextInt(CHUD_REACTIONS.length)];
        showChudReaction(reaction);
    }

    private void showFeedReaction() {
        String reaction = FEED_REACTIONS[ThreadLocalRandom.current().nextInt(FEED_REACTIONS.length)];
        showChudReaction(reaction);
    }

    private void showChudReaction(String reaction) {
        int sequence = ++reactionSequence;
        chudReaction.animate().cancel();
        chudReaction.setText(reaction);
        chudReaction.setVisibility(View.VISIBLE);
        chudReaction.setAlpha(0f);
        chudReaction.setScaleX(0.9f);
        chudReaction.setScaleY(0.9f);
        chudReaction.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180L).start();
        chudReaction.postDelayed(() -> {
            if (sequence != reactionSequence) return;
            chudReaction.animate().alpha(0f).setDuration(350L)
                    .withEndAction(() -> chudReaction.setVisibility(View.GONE)).start();
        }, 2600L);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
