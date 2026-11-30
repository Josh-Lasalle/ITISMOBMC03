package com.example.feedchud;

import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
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

public class BlackjackActivity extends AppCompatActivity {
    private GameRepository repository;
    private ListenerRegistration balanceListener;
    private View play, actions, hit, stand;
    private TextView coinCount, status, playerNumber, dealerNumber, playLabel;
    private boolean busy;
    private boolean gameActive;
    private int total;
    private int dealerTotal;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_blackjack);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        repository = new GameRepository();
        play = findViewById(R.id.blackjackPlay);
        actions = findViewById(R.id.blackjackActions);
        hit = findViewById(R.id.blackjackHit);
        stand = findViewById(R.id.blackjackStand);
        coinCount = findViewById(R.id.blackjackCoinCount);
        status = findViewById(R.id.blackjackStatus);
        playerNumber = findViewById(R.id.blackjackNumber);
        dealerNumber = findViewById(R.id.blackjackDealerNumber);
        playLabel = findViewById(R.id.blackjackPlayLabel);

        findViewById(R.id.blackjackback).setOnClickListener(v -> finish());
        play.setOnClickListener(v -> startGame());
        hit.setOnClickListener(v -> hit());
        stand.setOnClickListener(v -> stand());
    }

    @Override protected void onStart() {
        super.onStart();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { finish(); return; }
        balanceListener = repository.player(user.getUid()).addSnapshotListener(this, (snapshot, error) -> {
            if (error != null) {
                status.setText("Couldn't load Chud Coins.");
            } else if (snapshot != null && snapshot.exists()) {
                Long coins = snapshot.getLong("coins");
                coinCount.setText(String.valueOf(coins == null ? 0 : coins));
            }
        });
    }

    @Override protected void onStop() {
        if (balanceListener != null) { balanceListener.remove(); balanceListener = null; }
        super.onStop();
    }

    private void startGame() {
        if (busy) return;
        setBusy(true);
        status.setText("Starting game...");
        repository.startBlackjack(userId(), (coins, error) -> {
            if (isFinishing()) return;
            setBusy(false);
            if (error != null) { status.setText(error.getLocalizedMessage()); return; }
            coinCount.setText(String.valueOf(coins));
            total = 15;
            dealerTotal = 10 + ThreadLocalRandom.current().nextInt(2, 11);
            gameActive = true;
            showTotal(total);
            dealerNumber.setVisibility(View.GONE);
            play.setVisibility(View.GONE);
            actions.setVisibility(View.VISIBLE);
            status.setText("Your total is 15. Hit to draw, or stand to keep it.");
        });
    }

    private void hit() {
        if (busy) return;
        if (!gameActive) return;
        setBusy(true);
        total += ThreadLocalRandom.current().nextInt(1, 12);
        showTotal(total);
        setBusy(false);
        if (total > 21) {
            status.setText("Bust! You lose this game. No coins returned.");
            finishGame();
        } else status.setText("Your total is " + total + ". Hit again or stand.");
    }

    private void stand() {
        if (busy) return;
        if (!gameActive) return;
        setBusy(true);
        while (dealerTotal < 17) dealerTotal += ThreadLocalRandom.current().nextInt(1, 12);
        boolean won = dealerTotal > 21 || total > dealerTotal;
        repository.settleBlackjack(userId(), won, (coins, error) -> {
            if (isFinishing()) return;
            setBusy(false);
            if (error != null) { status.setText(error.getLocalizedMessage()); return; }
            showTotal(total);
            dealerNumber.setText("Dealer: " + dealerTotal);
            dealerNumber.setVisibility(View.VISIBLE);
            coinCount.setText(String.valueOf(coins));
            if (won) status.setText("You win! +200 Chud Coins!");
            else if (total == dealerTotal) status.setText("It's a tie. No payout this time.");
            else status.setText("Dealer wins. No coins returned.");
            finishGame();
        });
    }

    private void showTotal(long value) {
        playerNumber.setText(String.valueOf(value));
        playerNumber.setVisibility(View.VISIBLE);
        findViewById(R.id.blackjackNumberLabel).setVisibility(View.VISIBLE);
        playerNumber.setAlpha(0f);
        playerNumber.setScaleX(0.7f);
        playerNumber.setScaleY(0.7f);
        playerNumber.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void finishGame() {
        gameActive = false;
        actions.setVisibility(View.GONE);
        play.setVisibility(View.VISIBLE);
        playLabel.setText("PLAY AGAIN");
    }

    private void setBusy(boolean value) {
        busy = value;
        play.setEnabled(!value);
        hit.setEnabled(!value);
        stand.setEnabled(!value);
    }

    private String userId() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? "" : user.getUid();
    }

}
