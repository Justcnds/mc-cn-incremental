package com.cninc.hot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2680;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Player incremental progression state:
 * - 6 core upgrades (with Lv.4+ x2 compounding cost)
 * - Shop unlocked at >= 30 total upgrade points
 * - 25 stackable Trinkets (active ONLY in the 5 Hotbar slots 0..4!)
 * - 3-minute rotating shop (6 random items, permanent exponential manual refresh cost)
 * - Buffed Mini Iron Golems (first golem 2,000 gold, stronger every level)
 */
public final class IncPlayerState {
    public static final Gson GSON = new GsonBuilder().create();

    public static final int UPGRADE_POWER  = 0;
    public static final int UPGRADE_SPEED  = 1;
    public static final int UPGRADE_AOE    = 2;
    public static final int UPGRADE_CRIT   = 3;
    public static final int UPGRADE_MAGNET = 4;
    public static final int UPGRADE_REACH  = 5;

    public static final int UPGRADE_COUNT  = 6;
    public static final int[] MAX_LEVELS   = { 18, 14, 10, 18, 10, 10 };

    public static final int SHOP_UNLOCK_POINTS = 30;
    public static final long SHOP_REFRESH_INTERVAL_MS = 180_000L; // 3 minutes!
    public static final int SHOP_SLOTS = 6;

    // Milestone skill unlock levels
    public static final int SKILL_POWER_LV  = 6;
    public static final int SKILL_SPEED_LV  = 5;
    public static final int SKILL_AOE_LV    = 4;
    public static final int SKILL_CRIT_LV   = 5;
    public static final int SKILL_MAGNET_LV = 4;

    private static final double[] POWER_VALUES = {
            1, 2, 4, 8, 16, 34, 72, 155, 340, 780, 1800, 4200, 10000, 24000, 60000, 150000, 400000, 1100000, 3000000
    };
    private static final double[] SPEED_CPS = {
            2.2, 2.8, 3.5, 4.4, 5.5, 6.8, 8.5, 10.5, 13.0, 16.0, 19.5, 23.5, 28.0, 33.0, 38.0
    };
    private static final int[] AOE_CHAIN_BLOCKS = {
            1, 2, 3, 4, 6, 9, 13, 18, 25, 36, 50
    };
    private static final double[] CRIT_CHANCE = {
            0.05, 0.08, 0.11, 0.14, 0.17, 0.20, 0.23, 0.26, 0.29, 0.32, 0.35, 0.38, 0.41, 0.44, 0.46, 0.48, 0.50, 0.52, 0.54
    };
    private static final double[] CRIT_MULT = {
            1.5, 1.7, 1.9, 2.1, 2.3, 2.5, 2.7, 2.9, 3.1, 3.3, 3.5, 3.7, 3.9, 4.1, 4.4, 4.7, 5.0, 5.25, 5.5
    };
    private static final double[] GOLD_MULT = {
            1.0, 1.2, 1.45, 1.75, 2.1, 2.6, 3.2, 4.0, 5.0, 6.5, 8.5, 11.0, 15.0, 24.0, 38.0, 60.0, 95.0, 140.0, 200.0
    };
    private static final double[] MAGNET_RADIUS = {
            0.0, 4.0, 6.5, 9.5, 13.0, 17.5, 22.5, 28.5, 35.0, 42.5, 50.0
    };
    private static final double[] MAGNET_GOLD_BONUS = {
            1.0, 1.1, 1.2, 1.35, 1.5, 1.65, 1.85, 2.05, 2.3, 2.55, 2.8
    };

    // Master 25-Trinket Catalog (indices match IncBridge.ALL_TRINKETS 0..24)
    public static final String[] TRINKET_NAMES = {
            "皮革拳套", "铁拳套", "金拳套", "钻石拳套", "下界合金拳套",
            "皮革镐子", "铁镐子", "金镐子", "钻石镐子", "下界合金镐子",
            "初级连锁核心", "强化连锁核心", "终极连锁核心",
            "青铜贪婪徽章", "黄金贪婪徽章", "王冠贪婪徽章",
            "白银暴击戒指", "红宝石暴击戒指", "龙炎暴击戒指",
            "翡翠远望护符", "蓝晶远望护符", "星界远望护符",
            "铁制傀儡号角", "黄金傀儡号角", "钻石傀儡号角"
    };
    public static final String[] TRINKET_DESC = {
            "+15% 攻速", "+35% 攻速", "+65% 攻速", "+110% 攻速", "+180% 攻速",
            "+25% 伤害", "+65% 伤害", "+140% 伤害", "+260% 伤害", "+480% 伤害",
            "+2 连锁格", "+4 连锁格", "+8 连锁格",
            "+30% 金币", "+80% 金币", "+180% 金币",
            "+8%暴/+0.8x", "+15%暴/+1.8x", "+25%暴/+3.5x",
            "+2距/+6吸金", "+4距/+14吸金", "+7距/+26吸金",
            "+1傀儡/+50%伤", "+2傀儡/+120%伤", "+3傀儡/+250%伤"
    };
    public static final double[] TRINKET_COSTS = {
            10_000.0, 450_000.0, 25_000_000.0, 1_200_000_000.0, 50_000_000_000.0,
            15_000.0, 650_000.0, 35_000_000.0, 1_600_000_000.0, 65_000_000_000.0,
            120_000.0, 18_000_000.0, 2_500_000_000.0,
            100_000.0, 15_000_000.0, 2_000_000_000.0,
            110_000.0, 16_000_000.0, 2_200_000_000.0,
            80_000.0,  12_000_000.0, 1_600_000_000.0,
            150_000.0, 24_000_000.0, 3_500_000_000.0
    };

    // Legacy arrays kept for compatibility
    public static final double[] GAUNTLET_COSTS     = { 600, 3200, 22000, 180000, 1800000 };
    public static final int[]    GAUNTLET_SPEED_PCT = { 15, 35, 65, 110, 180 };
    public static final double[] PICKAXE_COSTS      = { 750, 4200, 28000, 240000, 2400000 };
    public static final int[]    PICKAXE_DAMAGE_PCT = { 25, 65, 140, 260, 480 };

    // Buffed Mini Iron Golem ("小铁傀儡") upgrades (first golem = 2,000 gold!)
    public static final int GOLEM_MAX_COUNT  = 8;
    public static final int GOLEM_MAX_DMG_LV = 12;
    public static final int GOLEM_MAX_SPD_LV = 10;
    private static final double[] GOLEM_DAMAGE_VALS = {
            18, 55, 160, 480, 1400, 4200, 13000, 42000, 140000, 480000, 1700000, 6000000, 22000000
    };
    private static final double[] GOLEM_SPEED_VALS = {
            1.2, 1.8, 2.6, 3.6, 4.8, 6.4, 8.2, 10.5, 13.0, 16.5, 20.0
    };

    public double gold = 0.0;
    public double goldPerSec = 0.0;
    public int[] levels = new int[UPGRADE_COUNT]; // [power, speed, aoe, crit, magnet, reach]
    public long blocksBroken = 0L;

    // Live stacked bonuses from the 5 active Trinket Hotbar slots (0..4 ONLY!)
    public int gearSpeedPct = 0;
    public int gearDamagePct = 0;
    public int gearChainBonus = 0;
    public int gearGoldPct = 0;
    public int gearCritChancePct = 0;
    public double gearCritMultBonus = 0.0;
    public int gearReachBonus = 0;
    public int gearMagnetBonus = 0;
    public int gearGolemCapBonus = 0;
    public int gearGolemDmgPct = 0;

    // 3-minute rotating shop state
    public int[] shopStock = { 0, 5, 10, 13, 16, 19 };
    public int shopBoughtMask = 0;
    public long shopNextRefreshMs = 0L;
    public int shopManualRefreshes = 0;

    // Mini Iron Golem progression
    public int golemCount = 0;
    public int golemDmgLv = 0;
    public int golemSpdLv = 0;

    // Live milestone skill state
    public long frenzyEndMs = 0L;
    public long goldRushEndMs = 0L;
    public int frenzyHits = 0;
    public int powerHits = 0;
    public int aoeBreaks = 0;
    public int critStreak = 0;

    public void reset() {
        this.gold = 0.0;
        this.goldPerSec = 0.0;
        this.levels = new int[UPGRADE_COUNT];
        this.blocksBroken = 0L;
        this.frenzyEndMs = 0L;
        this.goldRushEndMs = 0L;
        this.frenzyHits = 0;
        this.powerHits = 0;
        this.aoeBreaks = 0;
        this.critStreak = 0;
        this.gearSpeedPct = 0;
        this.gearDamagePct = 0;
        this.gearChainBonus = 0;
        this.gearGoldPct = 0;
        this.gearCritChancePct = 0;
        this.gearCritMultBonus = 0.0;
        this.gearReachBonus = 0;
        this.gearMagnetBonus = 0;
        this.gearGolemCapBonus = 0;
        this.gearGolemDmgPct = 0;
        this.golemCount = 0;
        this.golemDmgLv = 0;
        this.golemSpdLv = 0;
        this.shopManualRefreshes = 0;
        rollFreshShop(System.currentTimeMillis());
    }

    public void ensureLevelsSize() {
        if (levels == null) {
            levels = new int[UPGRADE_COUNT];
        } else if (levels.length < UPGRADE_COUNT) {
            int[] next = new int[UPGRADE_COUNT];
            System.arraycopy(levels, 0, next, 0, levels.length);
            levels = next;
        }
        if (shopStock == null || shopStock.length != SHOP_SLOTS) {
            shopStock = new int[]{ 0, 5, 10, 13, 16, 19 };
        }
    }

    public void rollFreshShop(long nowMs) {
        ensureLevelsSize();
        List<Integer> pool = new ArrayList<>();
        for (int i = 0; i < TRINKET_NAMES.length; i++) pool.add(i);
        Collections.shuffle(pool);
        for (int i = 0; i < SHOP_SLOTS; i++) {
            shopStock[i] = pool.get(i);
        }
        shopBoughtMask = 0;
        shopNextRefreshMs = nowMs + SHOP_REFRESH_INTERVAL_MS;
    }

    public double getManualRefreshCost() {
        // Exponential cost that NEVER resets on 3-minute auto-refresh!
        return Math.round(500.0 * Math.pow(2.8, shopManualRefreshes));
    }

    public int getTotalUpgradePoints() {
        ensureLevelsSize();
        int sum = 0;
        for (int i = 0; i < UPGRADE_COUNT; i++) sum += getLevel(i);
        return sum;
    }

    public boolean isShopUnlocked() {
        return getTotalUpgradePoints() >= SHOP_UNLOCK_POINTS;
    }

    public int getLevel(int id) {
        ensureLevelsSize();
        if (id < 0 || id >= levels.length) return 0;
        return Math.max(0, Math.min(MAX_LEVELS[id], levels[id]));
    }

    public boolean isMaxLevel(int id) {
        return getLevel(id) >= MAX_LEVELS[id];
    }

    public boolean hasPowerSkill()  { return getLevel(UPGRADE_POWER)  >= SKILL_POWER_LV; }
    public boolean hasSpeedSkill()  { return getLevel(UPGRADE_SPEED)  >= SKILL_SPEED_LV; }
    public boolean hasAoeSkill()    { return getLevel(UPGRADE_AOE)    >= SKILL_AOE_LV; }
    public boolean hasCritSkill()   { return getLevel(UPGRADE_CRIT)   >= SKILL_CRIT_LV; }
    public boolean hasMagnetSkill() { return getLevel(UPGRADE_MAGNET) >= SKILL_MAGNET_LV; }

    public boolean isFrenzyActive(long nowMs)   { return nowMs < frenzyEndMs; }
    public boolean isGoldRushActive(long nowMs) { return nowMs < goldRushEndMs; }

    public double getUpgradeCost(int id) {
        int lv = getLevel(id);
        double raw = switch (id) {
            case UPGRADE_POWER  -> 18.0 * Math.pow(2.45, lv);
            case UPGRADE_SPEED  -> 25.0 * Math.pow(2.65, lv);
            case UPGRADE_AOE    -> 2500.0 * Math.pow(3.20, lv);
            case UPGRADE_CRIT   -> 40.0 * Math.pow(2.55, lv);
            case UPGRADE_MAGNET -> 30.0 * Math.pow(2.90, lv);
            case UPGRADE_REACH  -> 2500.0 * Math.pow(3.00, lv);
            default -> 999999.0;
        };
        if (lv >= 4) raw *= Math.pow(2.0, lv - 3);
        return Math.round(raw);
    }

    public boolean canAffordAny() {
        for (int i = 0; i < UPGRADE_COUNT; i++) {
            if (!isMaxLevel(i) && gold + 1e-6 >= getUpgradeCost(i)) return true;
        }
        return false;
    }

    public double getPunchDamage() {
        return getPunchDamageAt(getLevel(UPGRADE_POWER));
    }

    public double getPunchDamageAt(int lv) {
        double base = POWER_VALUES[Math.max(0, Math.min(MAX_LEVELS[UPGRADE_POWER], lv))];
        return base * (1.0 + gearDamagePct / 100.0);
    }

    public double getPunchesPerSec() {
        double base = getBasePunchesPerSec();
        return isFrenzyActive(System.currentTimeMillis()) ? (base * 2.0) : base;
    }

    public double getBasePunchesPerSec() {
        return getPunchesPerSecAt(getLevel(UPGRADE_SPEED));
    }

    public double getPunchesPerSecAt(int lv) {
        double base = SPEED_CPS[Math.max(0, Math.min(MAX_LEVELS[UPGRADE_SPEED], lv))];
        return base * (1.0 + gearSpeedPct / 100.0);
    }

    public int getAoeChainCount() {
        return getAoeChainCountAt(getLevel(UPGRADE_AOE));
    }

    public int getAoeChainCountAt(int lv) {
        return AOE_CHAIN_BLOCKS[Math.max(0, Math.min(MAX_LEVELS[UPGRADE_AOE], lv))] + gearChainBonus;
    }

    public double getCritChance() {
        return Math.min(0.95, CRIT_CHANCE[getLevel(UPGRADE_CRIT)] + gearCritChancePct / 100.0);
    }

    public double getCritMult() {
        return CRIT_MULT[getLevel(UPGRADE_CRIT)] + gearCritMultBonus;
    }

    public double getGoldMult() {
        return getGoldMultAt(getLevel(UPGRADE_CRIT));
    }

    public double getGoldMultAt(int lv) {
        double base = GOLD_MULT[Math.max(0, Math.min(MAX_LEVELS[UPGRADE_CRIT], lv))];
        return base * (1.0 + gearGoldPct / 100.0);
    }

    public double getMagnetRadius() {
        return getMagnetRadiusAt(getLevel(UPGRADE_MAGNET));
    }

    public double getMagnetRadiusAt(int lv) {
        return MAGNET_RADIUS[Math.max(0, Math.min(MAX_LEVELS[UPGRADE_MAGNET], lv))] + gearMagnetBonus;
    }

    public double getMagnetGoldBonus() {
        return MAGNET_GOLD_BONUS[getLevel(UPGRADE_MAGNET)];
    }

    public double getMagnetGoldBonusAt(int lv) {
        return MAGNET_GOLD_BONUS[Math.max(0, Math.min(MAX_LEVELS[UPGRADE_MAGNET], lv))];
    }

    public double getExtraReach() {
        return getExtraReachAt(getLevel(UPGRADE_REACH));
    }

    public double getExtraReachAt(int lv) {
        return Math.max(0, Math.min(MAX_LEVELS[UPGRADE_REACH], lv)) + gearReachBonus;
    }

    // Mini Iron Golem formulas (first golem = 2,000 gold!)
    public int getEffectiveGolemCap() {
        return GOLEM_MAX_COUNT + gearGolemCapBonus;
    }

    public double getGolemCountCost() {
        double raw = 3500.0 * Math.pow(3.4, golemCount);
        if (golemCount >= 4) raw *= Math.pow(2.0, golemCount - 3);
        return Math.round(raw);
    }

    public double getGolemDmgCost() {
        double raw = 1800.0 * Math.pow(2.80, golemDmgLv);
        if (golemDmgLv >= 4) raw *= Math.pow(2.0, golemDmgLv - 3);
        return Math.round(raw);
    }

    public double getGolemSpdCost() {
        double raw = 2000.0 * Math.pow(2.90, golemSpdLv);
        if (golemSpdLv >= 4) raw *= Math.pow(2.0, golemSpdLv - 3);
        return Math.round(raw);
    }

    public double getGolemDamage() {
        return getGolemDamageAt(golemDmgLv);
    }

    public double getGolemDamageAt(int lv) {
        double base = GOLEM_DAMAGE_VALS[Math.max(0, Math.min(GOLEM_MAX_DMG_LV, lv))];
        return base * (1.0 + gearGolemDmgPct / 100.0);
    }

    public double getGolemSpeed() {
        return getGolemSpeedAt(golemSpdLv);
    }

    public double getGolemSpeedAt(int lv) {
        return GOLEM_SPEED_VALS[Math.max(0, Math.min(GOLEM_MAX_SPD_LV, lv))];
    }

    public static double computeBlockMaxHp(class_2680 state, IncConfig cfg) {
        class_2248 block = state.method_26204();
        double mult = (cfg != null) ? cfg.blockHpMultiplier : 1.0;
        if (block == class_2246.field_9987) return 30720000.0 * mult;
        float hard = block.method_36555();
        if (hard < 0f) return 30720000.0 * mult;
        double base;
        if (hard <= 0.15f) base = 5.0;
        else if (hard <= 0.7f) base = 10.0;
        else if (hard <= 1.6f) base = 55.0;
        else if (hard <= 2.5f) base = 32.0;
        else if (hard <= 4.5f) base = 240.0;
        else if (hard <= 12.0f) base = 5600.0;
        else if (hard <= 60.0f) base = 288000.0;
        else base = 4160000.0;
        return Math.max(2.0, Math.round(base * mult));
    }

    public static double computeBlockBaseGold(class_2680 state) {
        class_2248 block = state.method_26204();
        if (block == class_2246.field_9987) return 720000.0;
        float hard = block.method_36555();
        if (hard < 0f) return 720000.0;
        if (hard <= 0.15f) return 2.0;
        if (hard <= 0.7f) return 4.0;
        if (hard <= 1.6f) return 24.0;
        if (hard <= 2.5f) return 14.0;
        if (hard <= 4.5f) return 120.0;
        if (hard <= 12.0f) return 850.0;
        if (hard <= 60.0f) return 48000.0;
        return 168000.0;
    }

    public static String formatBigNumber(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "MAX";
        double abs = Math.abs(v);
        if (abs < 1000.0) {
            return String.valueOf((long) Math.floor(v + 1e-6));
        }
        String[] units = {"", "K", "M", "B", "T", "Qa", "Qi", "Sx"};
        int idx = 0;
        double scaled = v;
        while (Math.abs(scaled) >= 1000.0 && idx < units.length - 1) {
            scaled /= 1000.0;
            idx++;
        }
        if (Math.abs(scaled) >= 100.0) {
            return String.format(Locale.ROOT, "%.0f%s", scaled, units[idx]);
        } else if (Math.abs(scaled) >= 10.0) {
            return String.format(Locale.ROOT, "%.1f%s", scaled, units[idx]);
        }
        return String.format(Locale.ROOT, "%.2f%s", scaled, units[idx]);
    }
}
