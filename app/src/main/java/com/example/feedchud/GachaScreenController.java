package com.example.feedchud;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

public final class GachaScreenController {
    private final Activity activity;
    private final GachaCatalog.Banner banner;
    private final GameRepository repository = new GameRepository();
    private final TextView coinCount;
    private final View singlePull;
    private final View tenPull;
    private ListenerRegistration balanceListener;
    private boolean pulling;

    public GachaScreenController(Activity activity, int backId, int infoId,
                                 int coinCountId, int singlePullId, int tenPullId,
                                 int singleLabelId, int tenLabelId, GachaCatalog.Banner banner) {
        this.activity = activity;
        this.banner = banner;
        this.coinCount = activity.findViewById(coinCountId);
        this.singlePull = activity.findViewById(singlePullId);
        this.tenPull = activity.findViewById(tenPullId);
        View back = activity.findViewById(backId);
        View info = activity.findViewById(infoId);
        View singleLabel = activity.findViewById(singleLabelId);
        View tenLabel = activity.findViewById(tenLabelId);

        back.setOnClickListener(view -> activity.finish());
        info.setOnClickListener(view -> showOdds());
        singlePull.setOnClickListener(view -> pull(1));
        singleLabel.setOnClickListener(view -> pull(1));
        tenPull.setOnClickListener(view -> pull(10));
        tenLabel.setOnClickListener(view -> pull(10));
    }

    public void start() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            activity.finish();
            return;
        }
        balanceListener = repository.player(user.getUid()).addSnapshotListener(activity, (snapshot, error) -> {
            if (error != null) {
                Toast.makeText(activity, "Couldn't load Chud Coins: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            } else if (snapshot != null && snapshot.exists()) {
                Long coins = snapshot.getLong("coins");
                coinCount.setText(String.valueOf(coins == null ? 0 : coins));
            }
        });
    }

    public void stop() {
        if (balanceListener != null) {
            balanceListener.remove();
            balanceListener = null;
        }
    }

    private void pull(int count) {
        if (pulling) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            activity.finish();
            return;
        }

        pulling = true;
        setPullButtonsEnabled(false);
        repository.pullGacha(user.getUid(), banner, count, (items, newBalance, chudLevel, error) -> {
            if (activity.isFinishing()) return;
            pulling = false;
            setPullButtonsEnabled(true);
            if (error != null) {
                Toast.makeText(activity, error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            coinCount.setText(String.valueOf(newBalance));
            new GachaRevealDialog().show(activity, items, banner, chudLevel);
        });
    }

    private void setPullButtonsEnabled(boolean enabled) {
        singlePull.setEnabled(enabled);
        tenPull.setEnabled(enabled);
    }

    private void showOdds() {
        int singleCost = GachaCatalog.SINGLE_PULL_COST;
        int tenCost = GachaCatalog.TEN_PULL_COST;
        String bannerName = banner == GachaCatalog.Banner.FOOD ? "Food" : "Clothing";
        String details = bannerName + " pulls\n"
                + "1 pull: " + singleCost + " Chud Coins\n"
                + "10 pulls: " + tenCost + " Chud Coins\n\n"
                + GachaCatalog.oddsText();
        if (banner == GachaCatalog.Banner.FOOD) {
            details += "\n\nFeeding gives Common +10, Rare +25, Epic +50, or Legendary +100 growth points. 100 growth points adds one level.";
        }
        new AlertDialog.Builder(activity)
                .setTitle(bannerName + " Gacha Odds")
                .setMessage(details)
                .setPositiveButton("OK", null)
                .show();
    }
}
