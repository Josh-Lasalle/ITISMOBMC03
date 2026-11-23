package com.example.feedchud;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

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
}