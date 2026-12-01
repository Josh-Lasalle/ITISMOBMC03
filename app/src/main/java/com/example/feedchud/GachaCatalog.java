package com.example.feedchud;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Pull prices, rarity odds, and the items available in each banner. */
public final class GachaCatalog {
    public static final int SINGLE_PULL_COST = 100;
    public static final int TEN_PULL_COST = 900;
    public static final int GROWTH_POINTS_PER_LEVEL = 100;
    public static final int MAX_CHUD_LEVEL = 4;

    public enum Banner { FOOD, CLOTHING }
    public enum Rarity { COMMON, RARE, EPIC, LEGENDARY }

    public static final class Item {
        public final String id;
        public final String name;
        public final Rarity rarity;
        public final int imageResource;
        public final int foodGrowthPoints;
        public final int smallImageResource;
        public final int mediumImageResource;
        public final int largeImageResource;

        private Item(String id, String name, Rarity rarity, int imageResource, int foodGrowthPoints,
                     int smallImageResource, int mediumImageResource, int largeImageResource) {
            this.id = id;
            this.name = name;
            this.rarity = rarity;
            this.imageResource = imageResource;
            this.foodGrowthPoints = foodGrowthPoints;
            this.smallImageResource = smallImageResource;
            this.mediumImageResource = mediumImageResource;
            this.largeImageResource = largeImageResource;
        }

        /** Clothing remains a single inventory item; its sprite follows Chud's current level. */
        public int imageForChudLevel(long level) {
            if ("burger_suit_legendary".equals(id) && level == 2 && largeImageResource != 0) {
                return largeImageResource;
            }
            if (level <= 1 && smallImageResource != 0) return smallImageResource;
            if (level < 3) {
                if (mediumImageResource != 0) return mediumImageResource;
                if (largeImageResource != 0) return largeImageResource;
                if (smallImageResource != 0) return smallImageResource;
            }
            if (largeImageResource != 0) return largeImageResource;
            if (mediumImageResource != 0) return mediumImageResource;
            if (smallImageResource != 0) return smallImageResource;
            return imageResource;
        }
    }

    private static final Item[] FOOD_COMMON = {
            food("apple_common", "Apple", Rarity.COMMON, R.drawable.apple_common, 10),
            food("banana_common", "Banana", Rarity.COMMON, R.drawable.banana_common, 10),
            food("egg_common", "Egg", Rarity.COMMON, R.drawable.egg_common, 10),
            food("hotdog_common", "Hotdog", Rarity.COMMON, R.drawable.hotdog_common, 10),
            food("potatochip_common", "Potato Chips", Rarity.COMMON, R.drawable.potatochip_common, 10)
    };
    private static final Item[] FOOD_RARE = {
            food("barbecue_rare", "Barbecue", Rarity.RARE, R.drawable.barbecue_rare, 25),
            food("burger_rare", "Burger", Rarity.RARE, R.drawable.burger_rare, 25),
            food("cake_rare", "Cake", Rarity.RARE, R.drawable.cake_rare, 25),
            food("chicken_rare", "Chicken", Rarity.RARE, R.drawable.chicken_rare, 25),
            food("pizza_rare", "Pizza", Rarity.RARE, R.drawable.pizza_rare, 25)
    };
    private static final Item[] FOOD_EPIC = {
            food("ramen_epic", "Ramen", Rarity.EPIC, R.drawable.ramen_epic, 50),
            food("steak_epic", "Steak", Rarity.EPIC, R.drawable.steak_epic, 50),
            food("sushi_epic", "Sushi", Rarity.EPIC, R.drawable.sushi_epic, 50),
            food("takoyaki_epic", "Takoyaki", Rarity.EPIC, R.drawable.takoyaki_epic, 50)
    };
    private static final Item[] FOOD_LEGENDARY = {
            food("buffalo_wings_legendary", "Buffalo Wings", Rarity.LEGENDARY, R.drawable.buffalo_wings_legendary, 100),
            food("burger_legendary", "Royal Burger", Rarity.LEGENDARY, R.drawable.burger_legendary, 100),
            food("golden_sushi_legendary", "Golden Sushi", Rarity.LEGENDARY, R.drawable.golden_sushi_legendary, 100)
    };
    private static final Item[] ALL_FOOD = concat(FOOD_COMMON, FOOD_RARE, FOOD_EPIC, FOOD_LEGENDARY);

    private static final Item[] CLOTHING_COMMON = {
            clothing("banana_suit_common", "Banana Hat", Rarity.COMMON,
                    R.drawable.clothing_banana_small_common, 0, R.drawable.clothing_banana_big_common)
    };
    private static final Item[] CLOTHING_RARE = {
            clothing("wings_cape_rare", "Wing Cape", Rarity.RARE,
                    R.drawable.clothing_wings_small_rare, 0, R.drawable.clothing_wings_big_rare)
    };
    private static final Item[] CLOTHING_EPIC = {
            clothing("sushi_suit_epic", "Sushi Hat", Rarity.EPIC, R.drawable.clothing_sushi_epic)
    };
    private static final Item[] CLOTHING_LEGENDARY = {
            clothing("burger_suit_legendary", "Royal Burger Hat", Rarity.LEGENDARY,
                    R.drawable.clothing_burger_small_legendary,
                    R.drawable.clothing_burger_medium_legendary,
                    R.drawable.clothing_burger_big_legendary)
    };

    private GachaCatalog() { }

    public static Item draw(Banner banner) {
        int roll = ThreadLocalRandom.current().nextInt(100);
        Rarity rarity;
        if (roll < 80) rarity = Rarity.COMMON;
        else if (roll < 95) rarity = Rarity.RARE;
        else if (roll < 99) rarity = Rarity.EPIC;
        else rarity = Rarity.LEGENDARY;

        Item[] pool = pool(banner, rarity);
        return pool[ThreadLocalRandom.current().nextInt(pool.length)];
    }

    public static String oddsText() {
        return "Common 80%\nRare 15%\nEpic 4%\nLegendary 1%";
    }

    public static Item[] foodItems() {
        return ALL_FOOD.clone();
    }

    public static Item foodItem(String id) {
        for (Item item : ALL_FOOD) if (item.id.equals(id)) return item;
        return null;
    }

    public static Item[] clothingItems() {
        return concat(CLOTHING_COMMON, CLOTHING_RARE, CLOTHING_EPIC, CLOTHING_LEGENDARY);
    }

    public static Item clothingItem(String id) {
        for (Item item : clothingItems()) if (item.id.equals(id)) return item;
        return null;
    }

    public static String rarityName(Rarity rarity) {
        String value = rarity.name().toLowerCase(Locale.US);
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    /** Text colors chosen to match the rarity accents in the tray artwork. */
    public static int rarityColor(Rarity rarity) {
        switch (rarity) {
            case COMMON: return 0xFF68727A;
            case RARE: return 0xFF2779C7;
            case EPIC: return 0xFF8739A8;
            case LEGENDARY: return 0xFFB77900;
            default: return 0xFF000000;
        }
    }

    public static int closedTray(Rarity rarity) {
        switch (rarity) {
            case COMMON: return R.drawable.tray_common_opened;
            case RARE: return R.drawable.tray_rare_opened;
            case EPIC: return R.drawable.tray_epic_closed;
            case LEGENDARY: return R.drawable.tray_legendary_closed;
            default: throw new IllegalArgumentException("Unsupported rarity");
        }
    }

    public static int openedTray(Rarity rarity) {
        switch (rarity) {
            case COMMON: return R.drawable.tray_opened_common;
            case RARE: return R.drawable.tray_opened_rare;
            case EPIC: return R.drawable.tray_epic_opened;
            case LEGENDARY: return R.drawable.tray_legendary_opened;
            default: throw new IllegalArgumentException("Unsupported rarity");
        }
    }

    private static Item[] pool(Banner banner, Rarity rarity) {
        if (banner == Banner.FOOD) {
            switch (rarity) {
                case COMMON: return FOOD_COMMON;
                case RARE: return FOOD_RARE;
                case EPIC: return FOOD_EPIC;
                case LEGENDARY: return FOOD_LEGENDARY;
            }
        } else {
            switch (rarity) {
                case COMMON: return CLOTHING_COMMON;
                case RARE: return CLOTHING_RARE;
                case EPIC: return CLOTHING_EPIC;
                case LEGENDARY: return CLOTHING_LEGENDARY;
            }
        }
        throw new IllegalArgumentException("Unsupported gacha pool");
    }

    private static Item food(String id, String name, Rarity rarity, int imageResource, int levelGain) {
        return new Item(id, name, rarity, imageResource, levelGain, 0, 0, 0);
    }

    private static Item clothing(String id, String name, Rarity rarity, int imageResource) {
        return clothing(id, name, rarity, imageResource, 0, 0);
    }

    private static Item clothing(String id, String name, Rarity rarity,
                                 int smallImage, int mediumImage, int largeImage) {
        return new Item(id, name, rarity, smallImage, 0, smallImage, mediumImage, largeImage);
    }

    private static Item[] concat(Item[]... groups) {
        int size = 0;
        for (Item[] group : groups) size += group.length;
        Item[] result = new Item[size];
        int offset = 0;
        for (Item[] group : groups) {
            System.arraycopy(group, 0, result, offset, group.length);
            offset += group.length;
        }
        return result;
    }
}
