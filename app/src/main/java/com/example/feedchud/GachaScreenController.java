package com.example.feedchud;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import android.view.ViewGroup;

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
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(22);
        content.setPadding(pad, dp(8), pad, dp(8));
        TextView costs = infoText("1 pull: " + singleCost + " Chud Coins\n10 pulls: " + tenCost + " Chud Coins", 15, false);
        content.addView(costs, matchWrap());
        addSection(content, "DROP RATES");
        addRarityRow(content, GachaCatalog.Rarity.COMMON, "80%", null);
        addRarityRow(content, GachaCatalog.Rarity.RARE, "15%", null);
        addRarityRow(content, GachaCatalog.Rarity.EPIC, "4%", null);
        addRarityRow(content, GachaCatalog.Rarity.LEGENDARY, "1%", null);
        if (banner == GachaCatalog.Banner.FOOD) {
            addSection(content, "GROWTH PER FOOD ITEM");
            addRarityRow(content, GachaCatalog.Rarity.COMMON, null, "+10 growth");
            addRarityRow(content, GachaCatalog.Rarity.RARE, null, "+25 growth");
            addRarityRow(content, GachaCatalog.Rarity.EPIC, null, "+50 growth");
            addRarityRow(content, GachaCatalog.Rarity.LEGENDARY, null, "+100 growth");
            TextView note = infoText("100 growth points adds one level.", 12, false);
            LinearLayout.LayoutParams noteParams = matchWrap();
            noteParams.topMargin = dp(6);
            content.addView(note, noteParams);
        }
        new AlertDialog.Builder(activity)
                .setTitle(bannerName + " Gacha Odds")
                .setView(content)
                .setPositiveButton("OK", null)
                .show();
    }

    private void addSection(LinearLayout content, String label) {
        TextView section = infoText(label, 12, true);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(12);
        params.bottomMargin = dp(3);
        content.addView(section, params);
    }

    private void addRarityRow(LinearLayout content, GachaCatalog.Rarity rarity, String rate, String growth) {
        String detail = rate != null ? rate : growth;
        TextView row = infoText(GachaCatalog.rarityName(rarity) + "  " + detail, 14, true);
        row.setTextColor(GachaCatalog.rarityColor(rarity));
        content.addView(row, matchWrap());
    }

    private TextView infoText(String value, int size, boolean bold) {
        TextView text = new TextView(activity);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(0xFF2D2117);
        text.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
