package com.cninc.shell;

import net.minecraft.class_1792;
import net.minecraft.class_2960;
import net.minecraft.class_304;

public final class IncBridge {
    public static final String MOD_ID = "cninc";
    public static final String DISPLAY_NAME = "增量世界";
    public static final String MERCHANT_TAG = "cninc_merchant";

    public static final class_2960 C2S_ACTION = new class_2960(MOD_ID, "c2s_action");
    public static final class_2960 S2C_SYNC = new class_2960(MOD_ID, "s2c_sync");
    public static final class_2960 S2C_FX = new class_2960(MOD_ID, "s2c_fx");
    public static final class_2960 S2C_HOT_RELOAD = new class_2960(MOD_ID, "s2c_hot_reload");

    public static class_304 KEY_UPGRADE;
    public static class_1792 GOLD_COIN_ITEM;
    public static class_1792 PORTABLE_MERCHANT_ITEM;

    public static final class_1792[] GAUNTLET_ITEMS = new class_1792[5];
    public static final class_1792[] PICKAXE_ITEMS  = new class_1792[5];
    /**
     * Master 25-Trinket registry table:
     * 0..4   = 5 Gauntlets (Speed %)
     * 5..9   = 5 Pickaxes (Damage %)
     * 10..12 = 3 Chain Cores (+Chain blocks)
     * 13..15 = 3 Greed Emblems (+Gold %)
     * 16..18 = 3 Crit Ruby Rings (+Crit % & Mult)
     * 19..21 = 3 Reach & Magnet Charms (+Reach & +Magnet)
     * 22..24 = 3 Golem Horns (+Golem cap & +Golem Dmg %)
     */
    public static final int TRINKET_COUNT = 25;
    public static final class_1792[] ALL_TRINKETS = new class_1792[TRINKET_COUNT];
    public static final String[] TRINKET_IDS = {
            "leather_gauntlet", "iron_gauntlet", "gold_gauntlet", "diamond_gauntlet", "netherite_gauntlet",
            "leather_pickaxe",  "iron_pickaxe",  "gold_pickaxe",  "diamond_pickaxe",  "netherite_pickaxe",
            "chain_core_1",     "chain_core_2",  "chain_core_3",
            "greed_emblem_1",   "greed_emblem_2","greed_emblem_3",
            "crit_ring_1",      "crit_ring_2",   "crit_ring_3",
            "reach_charm_1",    "reach_charm_2", "reach_charm_3",
            "golem_horn_1",     "golem_horn_2",  "golem_horn_3"
    };

    private static volatile IncHotEngine engine;

    private IncBridge() {}

    public static IncHotEngine getEngine() { return engine; }
    public static void setEngine(IncHotEngine next) { engine = next; }

    public static int getTrinketIndex(class_1792 item) {
        if (item == null) return -1;
        for (int i = 0; i < TRINKET_COUNT; i++) {
            if (ALL_TRINKETS[i] == item) return i;
        }
        return -1;
    }

    public static boolean isTrinketItem(class_1792 item) {
        return getTrinketIndex(item) >= 0;
    }
}
