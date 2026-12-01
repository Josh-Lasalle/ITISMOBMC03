package com.example.feedchud;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/** Client-side game state for the class demo. */
public final class GameRepository {
    public static final int DAILY_LOGIN_REWARD = 300;
    public static final int TAP_REWARD = 1;
    public static final int BLACKJACK_ENTRY_FEE = 100;
    public static final int BLACKJACK_WIN_PAYOUT = 200;
    private static final TimeZone GAME_TIME_ZONE = TimeZone.getTimeZone("Asia/Manila");
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public interface DailyLoginCallback { void onComplete(boolean rewardGranted, Exception error); }
    public interface GachaCallback { void onComplete(List<GachaCatalog.Item> items, long newBalance, long chudLevel, Exception error); }
    public interface FeedCallback { void onComplete(long newLevel, long growthPoints, long levelsGained, Exception error); }
    public interface EquipCallback { void onComplete(Exception error); }
    public interface BlackjackCallback { void onComplete(long coins, Exception error); }

    public DocumentReference player(String uid) { return firestore.collection("users").document(uid); }

    public void ensureProfileAndClaimDailyLogin(String uid, String email, DailyLoginCallback callback) {
        DocumentReference ref = player(uid);
        String today = gameDate();
        long now = System.currentTimeMillis();
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            Map<String, Object> updates = new HashMap<>();
            boolean rewardGranted = false;
            if (!snapshot.exists()) {
                updates.put("email", email);
                String username = email == null || !email.contains("@") ? "ChudPlayer" : email.substring(0, email.indexOf('@'));
                username = username.replaceAll("[^A-Za-z0-9_ ]", "");
                if (username.isEmpty()) username = "ChudPlayer";
                updates.put("username", username.length() > 24 ? username.substring(0, 24) : username);
                updates.put("coins", (long) DAILY_LOGIN_REWARD);
                updates.put("level", 0L);
                updates.put("growthPoints", 0L);
                updates.put("lastFedAt", now);
                updates.put("tapCount", 0L);
                updates.put("foodInventory", new HashMap<String, Long>());
                updates.put("clothingInventory", new HashMap<String, Long>());
                updates.put("equippedClothing", "");
                updates.put("lastDailyLogin", today);
                rewardGranted = true;
            } else {
                long savedLevel = value(snapshot, "level");
                long level = Math.max(0L, Math.min(GachaCatalog.MAX_CHUD_LEVEL, savedLevel));
                Long lastFedAt = snapshot.getLong("lastFedAt");
                if (lastFedAt != null && now - lastFedAt >= 24L * 60L * 60L * 1000L) {
                    long missedDays = (now - lastFedAt) / (24L * 60L * 60L * 1000L);
                    level = Math.max(0L, level - missedDays);
                    updates.put("lastFedAt", lastFedAt + missedDays * 24L * 60L * 60L * 1000L);
                }
                if (level != savedLevel) updates.put("level", level);
                long growthPoints = value(snapshot, "growthPoints");
                if (snapshot.getLong("growthPoints") == null || level >= GachaCatalog.MAX_CHUD_LEVEL && growthPoints != 0L) {
                    updates.put("growthPoints", 0L);
                }
                if (snapshot.getString("username") == null) {
                    String username = email == null || !email.contains("@") ? "ChudPlayer" : email.substring(0, email.indexOf('@'));
                    username = username.replaceAll("[^A-Za-z0-9_ ]", "");
                    if (username.isEmpty()) username = "ChudPlayer";
                    updates.put("username", username.length() > 24 ? username.substring(0, 24) : username);
                }
                if (!today.equals(snapshot.getString("lastDailyLogin"))) {
                    updates.put("coins", value(snapshot, "coins") + DAILY_LOGIN_REWARD);
                    updates.put("lastDailyLogin", today);
                    rewardGranted = true;
                }
            }
            if (!updates.isEmpty()) tx.set(ref, updates, SetOptions.merge());
            return rewardGranted;
        }).addOnSuccessListener(rewardGranted -> callback.onComplete(rewardGranted, null))
                .addOnFailureListener(error -> callback.onComplete(false, error));
    }

    public void tapChud(String uid, DailyLoginCallback callback) {
        DocumentReference ref = player(uid);
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            if (!snapshot.exists()) throw new IllegalStateException("Player save was not found.");
            long coins = value(snapshot, "coins") + TAP_REWARD;
            long taps = value(snapshot, "tapCount") + 1;
            tx.update(ref, "coins", coins, "tapCount", taps);
            return true;
        }).addOnSuccessListener(ok -> callback.onComplete(true, null))
                .addOnFailureListener(error -> callback.onComplete(false, error));
    }

    public void feedFood(String uid, String foodId, FeedCallback callback) {
        GachaCatalog.Item item = GachaCatalog.foodItem(foodId);
        if (item == null) { callback.onComplete(0, 0, 0, new IllegalArgumentException("That food item is unavailable.")); return; }
        DocumentReference ref = player(uid);
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            if (!snapshot.exists()) throw new IllegalStateException("Player save was not found.");
            Map<String, Object> inventory = inventory(snapshot.get("foodInventory"));
            migrateLegacyInventory(inventory, GachaCatalog.Banner.FOOD);
            long currentLevel = Math.max(0L, Math.min(GachaCatalog.MAX_CHUD_LEVEL, value(snapshot, "level")));
            if (currentLevel >= GachaCatalog.MAX_CHUD_LEVEL) {
                throw new IllegalStateException("Chud has reached the maximum level (" + GachaCatalog.MAX_CHUD_LEVEL + ").");
            }
            long count = quantity(inventory.get(foodId));
            if (count <= 0) throw new IllegalStateException("You don't have any " + item.name + " to feed Chud.");
            if (count == 1) inventory.remove(foodId); else inventory.put(foodId, count - 1);
            long points = value(snapshot, "growthPoints") + item.foodGrowthPoints;
            long possibleLevels = points / GachaCatalog.GROWTH_POINTS_PER_LEVEL;
            long level = Math.min(GachaCatalog.MAX_CHUD_LEVEL, currentLevel + possibleLevels);
            long levels = level - currentLevel;
            long remainder = level >= GachaCatalog.MAX_CHUD_LEVEL ? 0L : points % GachaCatalog.GROWTH_POINTS_PER_LEVEL;
            tx.update(ref, "foodInventory", inventory, "level", level,
                    "growthPoints", remainder, "lastFedAt", System.currentTimeMillis());
            return new FeedResult(level, remainder, levels);
        }).addOnSuccessListener(result -> callback.onComplete(result.level, result.growthPoints, result.levelsGained, null))
                .addOnFailureListener(error -> callback.onComplete(0, 0, 0, error));
    }

    public void equipClothing(String uid, String clothingId, EquipCallback callback) {
        DocumentReference ref = player(uid);
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            if (!snapshot.exists()) throw new IllegalStateException("Player save was not found.");
            if (clothingId != null && !clothingId.isEmpty()) {
                if (GachaCatalog.clothingItem(clothingId) == null) throw new IllegalArgumentException("That clothing item is unavailable.");
                Map<String, Object> owned = inventory(snapshot.get("clothingInventory"));
                migrateLegacyInventory(owned, GachaCatalog.Banner.CLOTHING);
                if (quantity(owned.get(clothingId)) <= 0) throw new IllegalStateException("You don't own that clothing item.");
            }
            tx.update(ref, "equippedClothing", clothingId == null ? "" : clothingId);
            return true;
        }).addOnSuccessListener(ignored -> callback.onComplete(null))
                .addOnFailureListener(callback::onComplete);
    }

    public void pullGacha(String uid, GachaCatalog.Banner banner, int count, GachaCallback callback) {
        if (count != 1 && count != 10) {
            callback.onComplete(null, 0, 0, new IllegalArgumentException("Choose one pull or ten pulls."));
            return;
        }
        long cost = count == 1 ? GachaCatalog.SINGLE_PULL_COST : GachaCatalog.TEN_PULL_COST;
        List<GachaCatalog.Item> rewards = new ArrayList<>();
        for (int i = 0; i < count; i++) rewards.add(GachaCatalog.draw(banner));
        DocumentReference ref = player(uid);
        String field = banner == GachaCatalog.Banner.FOOD ? "foodInventory" : "clothingInventory";
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            if (!snapshot.exists()) throw new IllegalStateException("Player save was not found.");
            long coins = value(snapshot, "coins");
            if (coins < cost) throw new IllegalStateException("Not enough Chud Coins. This pull costs " + cost + ".");
            Map<String, Object> owned = inventory(snapshot.get(field));
            migrateLegacyInventory(owned, banner);
            for (GachaCatalog.Item item : rewards) owned.put(item.id, quantity(owned.get(item.id)) + 1);
            long newBalance = coins - cost;
            long level = value(snapshot, "level");
            tx.update(ref, "coins", newBalance, field, owned);
            return new PullResult(newBalance, level);
        }).addOnSuccessListener(result -> callback.onComplete(rewards, result.balance, result.level, null))
                .addOnFailureListener(error -> callback.onComplete(null, 0, 0, error));
    }

    public void startBlackjack(String uid, BlackjackCallback callback) {
        DocumentReference ref = player(uid);
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            if (!snapshot.exists()) throw new IllegalStateException("Player save was not found.");
            long coins = value(snapshot, "coins");
            if (coins < BLACKJACK_ENTRY_FEE) throw new IllegalStateException("A game costs 100 Chud Coins.");
            long remaining = coins - BLACKJACK_ENTRY_FEE;
            tx.update(ref, "coins", remaining);
            return remaining;
        }).addOnSuccessListener(coins -> callback.onComplete(coins, null))
                .addOnFailureListener(error -> callback.onComplete(0, error));
    }

    public void settleBlackjack(String uid, boolean won, BlackjackCallback callback) {
        DocumentReference ref = player(uid);
        firestore.runTransaction(tx -> {
            DocumentSnapshot snapshot = tx.get(ref);
            if (!snapshot.exists()) throw new IllegalStateException("Player save was not found.");
            long coins = value(snapshot, "coins") + (won ? BLACKJACK_WIN_PAYOUT : 0);
            if (won) tx.update(ref, "coins", coins);
            return coins;
        }).addOnSuccessListener(coins -> callback.onComplete(coins, null))
                .addOnFailureListener(error -> callback.onComplete(0, error));
    }

    private static long value(DocumentSnapshot snapshot, String key) {
        Long value = snapshot.getLong(key);
        return value == null ? 0L : value;
    }

    private static long quantity(Object value) { return value instanceof Number ? ((Number) value).longValue() : 0L; }

    private static Map<String, Object> inventory(Object stored) {
        Map<String, Object> result = new HashMap<>();
        if (stored instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) stored).entrySet()) {
                if (entry.getKey() instanceof String && entry.getValue() instanceof Number) {
                    result.put((String) entry.getKey(), ((Number) entry.getValue()).longValue());
                }
            }
        }
        return result;
    }

    private static void migrateLegacyInventory(Map<String, Object> inventory, GachaCatalog.Banner banner) {
        if (banner == GachaCatalog.Banner.FOOD) {
            mergeLegacy(inventory, "starlight_sushi_mythic", "golden_sushi_legendary");
        } else {
            mergeLegacy(inventory, "banana_small_common", "banana_suit_common");
            mergeLegacy(inventory, "banana_big_common", "banana_suit_common");
            mergeLegacy(inventory, "wings_small_rare", "wings_cape_rare");
            mergeLegacy(inventory, "wings_big_rare", "wings_cape_rare");
            mergeLegacy(inventory, "burger_medium_legendary", "burger_suit_legendary");
            mergeLegacy(inventory, "burger_big_legendary", "burger_suit_legendary");
            mergeLegacy(inventory, "sovereign_burger_mythic", "burger_suit_legendary");
        }
    }

    private static void mergeLegacy(Map<String, Object> inventory, String oldId, String newId) {
        Object oldValue = inventory.remove(oldId);
        if (!(oldValue instanceof Number)) return;
        inventory.put(newId, quantity(inventory.get(newId)) + quantity(oldValue));
    }

    private static final class FeedResult {
        final long level, growthPoints, levelsGained;
        FeedResult(long level, long growthPoints, long levelsGained) {
            this.level = level; this.growthPoints = growthPoints; this.levelsGained = levelsGained;
        }
    }

    private static final class PullResult {
        final long balance, level;
        PullResult(long balance, long level) { this.balance = balance; this.level = level; }
    }

    private String gameDate() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        dateFormat.setTimeZone(GAME_TIME_ZONE);
        return dateFormat.format(new Date());
    }
}
