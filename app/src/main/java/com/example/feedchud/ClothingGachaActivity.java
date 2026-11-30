package com.example.feedchud;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ClothingGachaActivity extends AppCompatActivity {
    private GachaScreenController gachaController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_clothing_gacha);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        gachaController = new GachaScreenController(this,
                R.id.gachabackclothing, R.id.gachaInfo, R.id.coinCount,
                R.id.pullSingleButton, R.id.pullTenButton,
                R.id.pullSingleLabel, R.id.pullTenLabel,
                GachaCatalog.Banner.CLOTHING);
    }

    @Override
    protected void onStart() {
        super.onStart();
        gachaController.start();
    }

    @Override
    protected void onStop() {
        gachaController.stop();
        super.onStop();
    }
}
