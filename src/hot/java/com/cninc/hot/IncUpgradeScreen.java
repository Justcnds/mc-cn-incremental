package com.cninc.hot;

import com.cninc.shell.IncBridge;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Unified 3:4 Auto-Fit Pixel-Art Hub ("增量工坊"):
 * - Tab 0: 能力升级 (6 core upgrades with segmented glowing pixel battery bars)
 * - Tab 1: 饰品商店 (Unlocked at >= 30 total upgrade points; 6 random rotating Trinkets every 3 min + exponential paid refresh)
 * - Tab 2: 铁傀儡工坊 (Unlocked at >= 30 total upgrade points; buffed Mini Iron Golems starting at 2,000 gold)
 */
public final class IncUpgradeScreen extends class_437 {
    private static final class_2960 TEX_PANEL       = new class_2960(IncBridge.MOD_ID, "textures/gui/upgrade_panel.png");
    private static final class_2960 TEX_CARD_NORMAL = new class_2960(IncBridge.MOD_ID, "textures/gui/card_normal.png");
    private static final class_2960 TEX_CARD_HOVER  = new class_2960(IncBridge.MOD_ID, "textures/gui/card_hover.png");
    private static final class_2960 TEX_CARD_AFFORD = new class_2960(IncBridge.MOD_ID, "textures/gui/card_afford.png");
    private static final class_2960 TEX_BTN_GOLD    = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_gold.png");
    private static final class_2960 TEX_BTN_GOLD_H  = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_gold_hover.png");
    private static final class_2960 TEX_BTN_LOCKED  = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_locked.png");
    private static final class_2960 TEX_BTN_MAX     = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_max.png");
    private static final class_2960 TEX_ICONS       = new class_2960(IncBridge.MOD_ID, "textures/gui/icons.png");

    private static final class_2960[] TRINKET_TEX = new class_2960[IncBridge.TRINKET_COUNT];
    static {
        for (int i = 0; i < IncBridge.TRINKET_COUNT; i++) {
            TRINKET_TEX[i] = new class_2960(IncBridge.MOD_ID, "textures/item/" + IncBridge.TRINKET_IDS[i] + ".png");
        }
    }

    private static final String[] NAMES = {
            "单拳力量", "双手欧拉攻速", "连锁破坏", "暴击与金币倍增", "磁力吸金范围", "攻击距离"
    };
    private static final int[] SKILL_LVS = {
            IncPlayerState.SKILL_POWER_LV,
            IncPlayerState.SKILL_SPEED_LV,
            IncPlayerState.SKILL_AOE_LV,
            IncPlayerState.SKILL_CRIT_LV,
            IncPlayerState.SKILL_MAGNET_LV,
            -1
    };

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 330;
    private static final int CARD_W  = 294;
    private static final int CARD_H  = 40;
    private static final int BTN_W   = 78;
    private static final int BTN_H   = 24;

    private final class_437 parent;
    private final IncHotEngineImpl engine;
    private final long openMs = System.currentTimeMillis();
    private int tab; // 0 = 能力升级, 1 = 饰品商店, 2 = 铁傀儡工坊

    public IncUpgradeScreen(class_437 parent, IncHotEngineImpl engine) {
        this(parent, engine, 0);
    }

    public IncUpgradeScreen(class_437 parent, IncHotEngineImpl engine, int initialTab) {
        super(class_2561.method_43470("增量工坊"));
        this.parent = parent;
        this.engine = engine;
        this.tab = initialTab;
    }

    @Override
    public boolean method_25421() { return false; }

    @Override
    public void method_25419() {
        if (this.field_22787 != null) this.field_22787.method_1507(parent);
    }

    @Override
    public boolean method_25404(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || (IncBridge.KEY_UPGRADE != null && IncBridge.KEY_UPGRADE.method_1417(keyCode, scanCode))) {
            method_25419();
            return true;
        }
        return super.method_25404(keyCode, scanCode, modifiers);
    }

    private int panelX() { return (this.field_22789 - PANEL_W) / 2; }
    private int panelY() { return (this.field_22790 - PANEL_H) / 2; }

    private float computeFitScale() {
        float safeW = this.field_22790 * 0.72f;
        float safeH = this.field_22790 * 0.90f;
        return Math.max(0.42f, Math.min(1.0f, Math.min(safeW / PANEL_W, safeH / PANEL_H)));
    }

    private double toLocalX(double mx) {
        float sc = computeFitScale();
        return this.field_22789 / 2.0 + (mx - this.field_22789 / 2.0) / sc;
    }

    private double toLocalY(double my) {
        float sc = computeFitScale();
        return this.field_22790 / 2.0 + (my - this.field_22790 / 2.0) / sc;
    }

    @Override
    public void method_25394(class_332 ctx, int mouseX, int mouseY, float delta) {
        ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0x800B080A);

        float t = Math.min(1f, (System.currentTimeMillis() - openMs) / 210f);
        float ease = 1f - (float) Math.pow(1f - t, 3.0);
        float scale = computeFitScale() * (0.90f + 0.10f * ease);
        int lmx = (int) Math.round(toLocalX(mouseX));
        int lmy = (int) Math.round(toLocalY(mouseY));

        int px = panelX();
        int py = panelY();

        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416(this.field_22789 / 2f, this.field_22790 / 2f, 0f);
        ctx.method_51448().method_22905(scale, scale, 1f);
        ctx.method_51448().method_46416(-this.field_22789 / 2f, -this.field_22790 / 2f, 0f);

        // Panel background (scaled cleanly to PANEL_H)
        ctx.method_25293(TEX_PANEL, px, py, PANEL_W, PANEL_H, 0f, 0f, 320, 308, 320, 308);

        IncPlayerState st = engine.getClientState();
        st.ensureLevelsSize();
        boolean dev = IncConfig.get().devMode;
        boolean unlocked = st.isShopUnlocked() || dev;

        // Header
        String hdr = dev ? "增量工坊 · [开发模式]" : "增量工坊";
        ctx.method_25303(this.field_22793, hdr, px + 16, py + 14, dev ? 0xFF74FFB2 : 0xFFFFE7A0);
        String goldText = "金币 " + IncPlayerState.formatBigNumber(st.gold);
        int gw = this.field_22793.method_1727(goldText);
        ctx.method_25303(this.field_22793, goldText, px + PANEL_W - gw - 16, py + 14, 0xFFFFD84D);

        // 3 Top Tabs
        int tabY = py + 41;
        int tabW = 94;
        int tabH = 18;
        drawTab(ctx, px + 13, tabY, tabW, tabH, "能力升级", tab == 0, true, lmx, lmy);
        drawTab(ctx, px + 113, tabY, tabW, tabH, unlocked ? "饰品商店" : "🔒饰品商店", tab == 1, unlocked, lmx, lmy);
        drawTab(ctx, px + 213, tabY, tabW, tabH, unlocked ? "铁傀儡工坊" : "🔒铁傀儡", tab == 2, unlocked, lmx, lmy);

        if (tab == 0) {
            renderUpgradesTab(ctx, st, px, py + 64, lmx, lmy);
        } else if (!unlocked) {
            renderLockedNotice(ctx, st, px, py + 64);
        } else if (tab == 1) {
            renderTrinketShopTab(ctx, st, px, py + 64, lmx, lmy);
        } else {
            renderGolemTab(ctx, st, px, py + 64, lmx, lmy);
        }

        ctx.method_51448().method_22909();
    }

    private void renderUpgradesTab(class_332 ctx, IncPlayerState st, int px, int startY, int lmx, int lmy) {
        int cardX = px + (PANEL_W - CARD_W) / 2;
        for (int i = 0; i < IncPlayerState.UPGRADE_COUNT; i++) {
            int cy = startY + i * (CARD_H + 3);
            boolean max = st.isMaxLevel(i);
            double cost = st.getUpgradeCost(i);
            boolean afford = !max && st.gold + 1e-6 >= cost;
            boolean hovered = inBox(lmx, lmy, cardX, cy, CARD_W, CARD_H);

            class_2960 cardTex = afford ? TEX_CARD_AFFORD : (hovered ? TEX_CARD_HOVER : TEX_CARD_NORMAL);
            ctx.method_25290(cardTex, cardX, cy, 0f, 0f, CARD_W, CARD_H, CARD_W, CARD_H);
            ctx.method_25290(TEX_ICONS, cardX + 11, cy + 12, i * 16f, 0f, 16, 16, 96, 16);

            int lv = st.getLevel(i);
            int maxLv = IncPlayerState.MAX_LEVELS[i];
            ctx.method_25303(this.field_22793, NAMES[i], cardX + 38, cy + 6, afford ? 0xFFFFF4CC : 0xFFF5F0E6);

            String statLine = formatStatTransition(st, i);
            int nameW = this.field_22793.method_1727(NAMES[i]);
            ctx.method_25303(this.field_22793, statLine, cardX + 44 + nameW, cy + 6, afford ? 0xFF8CE99A : 0xFF9EC5FE);

            drawBatteryBar(ctx, cardX + 38, cy + 21, 156, 11, lv, maxLv, SKILL_LVS[i]);

            int bx = cardX + CARD_W - BTN_W - 7;
            int by = cy + (CARD_H - BTN_H) / 2;
            class_2960 btnTex = max ? TEX_BTN_MAX : (afford ? (hovered ? TEX_BTN_GOLD_H : TEX_BTN_GOLD) : TEX_BTN_LOCKED);
            ctx.method_25290(btnTex, bx, by, 0f, 0f, BTN_W, BTN_H, BTN_W, BTN_H);

            String btnLabel = max ? "已满级" : IncPlayerState.formatBigNumber(cost) + " 金";
            int btnTextCol = max ? 0xFFD8FFE4 : (afford ? 0xFFFFFBE0 : 0xFF8F899B);
            ctx.method_25300(this.field_22793, btnLabel, bx + BTN_W / 2, by + 8, btnTextCol);
        }
    }

    private void renderLockedNotice(class_332 ctx, IncPlayerState st, int px, int startY) {
        int pts = st.getTotalUpgradePoints();
        int cx = px + PANEL_W / 2;
        ctx.method_25300(this.field_22793, "🔒 神秘商店与铁傀儡尚未解锁", cx, startY + 72, 0xFFFFD84D);
        ctx.method_25300(this.field_22793, "6 项能力总升级点数达到 30 级自动解锁", cx, startY + 92, 0xFFD8D0E4);
        ctx.method_25300(this.field_22793, "当前进度：" + pts + " / " + IncPlayerState.SHOP_UNLOCK_POINTS, cx, startY + 110, 0xFF8CE99A);
        drawBatteryBar(ctx, cx - 90, startY + 130, 180, 14, Math.min(30, pts), 30, -1);
    }

    private void renderTrinketShopTab(class_332 ctx, IncPlayerState st, int px, int startY, int lmx, int lmy) {
        // Active 5-slot Trinket summary tip
        ctx.method_25300(this.field_22793, "饰品仅放底部 5 格快捷栏生效（可完全叠加！）", px + PANEL_W / 2, startY + 2, 0xFFA6E8C8);

        // 2x3 Grid of 6 Rotating Trinkets
        int colW = 142;
        int rowH = 60;
        int gridY = startY + 16;

        for (int s = 0; s < IncPlayerState.SHOP_SLOTS; s++) {
            int col = s % 2;
            int row = s / 2;
            int cx = px + 13 + col * (colW + 10);
            int cy = gridY + row * (rowH + 6);

            int tid = Math.max(0, Math.min(IncBridge.TRINKET_COUNT - 1, st.shopStock[s]));
            boolean bought = (st.shopBoughtMask & (1 << s)) != 0;
            double cost = IncPlayerState.TRINKET_COSTS[tid];
            boolean afford = !bought && st.gold + 1e-6 >= cost;
            boolean hov = inBox(lmx, lmy, cx, cy, colW, rowH);

            int bg = bought ? 0xBB1C2420 : (afford ? (hov ? 0xDD443824 : 0xCC30281E) : 0xBB1E1C26);
            int border = bought ? 0xFF3E6850 : (afford ? 0xFFF5C542 : 0xFF443E52);
            ctx.method_25294(cx, cy, cx + colW, cy + rowH, bg);
            drawBorder(ctx, cx, cy, colW, rowH, border);

            // Recessed 20x20 icon slot + crisp 16x16 pixel-art Trinket icon
            ctx.method_25294(cx + 6, cy + 10, cx + 26, cy + 30, 0xCC14101A);
            ctx.method_25290(TRINKET_TEX[tid], cx + 8, cy + 12, 0f, 0f, 16, 16, 16, 16);

            ctx.method_25303(this.field_22793, IncPlayerState.TRINKET_NAMES[tid], cx + 31, cy + 8, 0xFFFFF4D8);
            ctx.method_25303(this.field_22793, IncPlayerState.TRINKET_DESC[tid], cx + 31, cy + 20, 0xFF8CE99A);

            // Buy button
            int bw = 72;
            int bh = 18;
            int bx = cx + colW - bw - 6;
            int by = cy + rowH - bh - 5;
            class_2960 bTex = bought ? TEX_BTN_MAX : (afford ? (hov ? TEX_BTN_GOLD_H : TEX_BTN_GOLD) : TEX_BTN_LOCKED);
            ctx.method_25293(bTex, bx, by, bw, bh, 0f, 0f, 78, 24, 78, 24);
            String bTxt = bought ? "已售罄" : IncPlayerState.formatBigNumber(cost) + " 金";
            ctx.method_25300(this.field_22793, bTxt, bx + bw / 2, by + 5, bought ? 0xFFD8FFE4 : (afford ? 0xFFFFFBE0 : 0xFF9690A4));
        }

        // Bottom Bar: Live 3-minute countdown + Exponential Paid Refresh button!
        int barY = startY + 222;
        long remMs = Math.max(0L, st.shopNextRefreshMs - System.currentTimeMillis());
        long sec = remMs / 1000L;
        String timerStr = String.format(Locale.ROOT, "自动刷新 %02d:%02d", sec / 60, sec % 60);
        ctx.method_25303(this.field_22793, timerStr, px + 16, barY + 7, 0xFFC8D4E8);

        double refCost = st.getManualRefreshCost();
        boolean canRef = IncConfig.get().devMode || (st.gold + 1e-6 >= refCost);
        int rw = 148;
        int rh = 22;
        int rx = px + PANEL_W - rw - 14;
        boolean rHov = inBox(lmx, lmy, rx, barY, rw, rh);
        ctx.method_25293(canRef ? (rHov ? TEX_BTN_GOLD_H : TEX_BTN_GOLD) : TEX_BTN_LOCKED, rx, barY, rw, rh, 0f, 0f, 78, 24, 78, 24);
        String refLabel = IncConfig.get().devMode ? "立即刷新 (开发免费)" : ("立即刷新 (" + IncPlayerState.formatBigNumber(refCost) + "金)");
        ctx.method_25300(this.field_22793, refLabel, rx + rw / 2, barY + 7, canRef ? 0xFFFFFBE0 : 0xFF9690A4);
    }

    private void renderGolemTab(class_332 ctx, IncPlayerState st, int px, int startY, int lmx, int lmy) {
        int cardX = px + 13;
        int cardW = PANEL_W - 26;
        int cardH = 62;
        int cap = st.getEffectiveGolemCap();

        drawGolemCard(ctx, cardX, startY + 10, cardW, cardH,
                "雇佣小铁傀儡数量",
                st.golemCount >= cap ? cap + " 只满编" : st.golemCount + " -> " + (st.golemCount + 1) + " 只",
                st.golemCount, cap, st.getGolemCountCost(), st.gold, lmx, lmy);

        drawGolemCard(ctx, cardX, startY + 10 + (cardH + 10), cardW, cardH,
                "小铁傀儡自动伤害",
                st.golemDmgLv >= IncPlayerState.GOLEM_MAX_DMG_LV
                        ? IncPlayerState.formatBigNumber(st.getGolemDamage()) + " 伤害"
                        : IncPlayerState.formatBigNumber(st.getGolemDamage()) + " -> " + IncPlayerState.formatBigNumber(st.getGolemDamageAt(st.golemDmgLv + 1)),
                st.golemDmgLv, IncPlayerState.GOLEM_MAX_DMG_LV, st.getGolemDmgCost(), st.gold, lmx, lmy);

        drawGolemCard(ctx, cardX, startY + 10 + 2 * (cardH + 10), cardW, cardH,
                "小铁傀儡攻击速度",
                st.golemSpdLv >= IncPlayerState.GOLEM_MAX_SPD_LV
                        ? String.format(Locale.ROOT, "%.1f 次/秒", st.getGolemSpeed())
                        : String.format(Locale.ROOT, "%.1f -> %.1f 次/秒", st.getGolemSpeed(), st.getGolemSpeedAt(st.golemSpdLv + 1)),
                st.golemSpdLv, IncPlayerState.GOLEM_MAX_SPD_LV, st.getGolemSpdCost(), st.gold, lmx, lmy);
    }

    private void drawGolemCard(class_332 ctx, int x, int y, int w, int h,
                               String title, String statText, int lv, int maxLv,
                               double cost, double playerGold, int lmx, int lmy) {
        boolean max = lv >= maxLv;
        boolean afford = !max && playerGold + 1e-6 >= cost;
        boolean hov = inBox(lmx, lmy, x, y, w, h);

        ctx.method_25294(x, y, x + w, y + h, afford ? (hov ? 0xDD423626 : 0xCC302820) : 0xBB1E2028);
        drawBorder(ctx, x, y, w, h, max ? 0xFF4AD98C : (afford ? 0xFFF5C542 : 0xFF3E4652));

        ctx.method_25303(this.field_22793, title, x + 12, y + 10, 0xFFFFF0C8);
        int tw = this.field_22793.method_1727(title);
        ctx.method_25303(this.field_22793, statText, x + 18 + tw, y + 10, 0xFF8CE99A);

        drawBatteryBar(ctx, x + 12, y + 32, 180, 14, lv, Math.max(1, maxLv), -1);

        int bx = x + w - BTN_W - 10;
        int by = y + (h - BTN_H) / 2;
        class_2960 bTex = max ? TEX_BTN_MAX : (afford ? (hov ? TEX_BTN_GOLD_H : TEX_BTN_GOLD) : TEX_BTN_LOCKED);
        ctx.method_25290(bTex, bx, by, 0f, 0f, BTN_W, BTN_H, BTN_W, BTN_H);
        String btnTxt = max ? "已满级" : IncPlayerState.formatBigNumber(cost) + " 金";
        ctx.method_25300(this.field_22793, btnTxt, bx + BTN_W / 2, by + 8, max ? 0xFFD8FFE4 : (afford ? 0xFFFFFBE0 : 0xFF9993A6));
    }

    private void drawTab(class_332 ctx, int x, int y, int w, int h, String label, boolean active, boolean enabled, int lmx, int lmy) {
        boolean hov = inBox(lmx, lmy, x, y, w, h);
        class_2960 tex = active ? TEX_BTN_GOLD : (enabled && hov ? TEX_BTN_GOLD_H : TEX_BTN_LOCKED);
        ctx.method_25293(tex, x, y, w, h, 0f, 0f, 78, 24, 78, 24);
        ctx.method_25300(this.field_22793, label, x + w / 2, y + 5, active ? 0xFFFFFBE6 : (enabled ? 0xFFD6DCE8 : 0xFF8A8496));
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) return super.method_25402(mouseX, mouseY, button);
        double lx = toLocalX(mouseX);
        double ly = toLocalY(mouseY);
        int px = panelX();
        int py = panelY();

        // 3 Top Tabs
        int tabY = py + 41;
        if (button == 0 && inBox(lx, ly, px + 13, tabY, 94, 18)) { tab = 0; return true; }
        if (button == 0 && inBox(lx, ly, px + 113, tabY, 94, 18)) { tab = 1; return true; }
        if (button == 0 && inBox(lx, ly, px + 213, tabY, 94, 18)) { tab = 2; return true; }

        IncPlayerState st = engine.getClientState();
        boolean dev = IncConfig.get().devMode;
        boolean devShift = dev && class_437.method_25442();
        boolean unlocked = st.isShopUnlocked() || dev;
        int startY = py + 64;

        if (tab == 0) {
            int cardX = px + (PANEL_W - CARD_W) / 2;
            for (int i = 0; i < IncPlayerState.UPGRADE_COUNT; i++) {
                int cy = startY + i * (CARD_H + 3);
                if (inBox(lx, ly, cardX, cy, CARD_W, CARD_H)) {
                    if (devShift) {
                        IncHotEngineImpl.sendC2SAction("dev_upgrade", i + "|" + (button == 0 ? 1 : -1));
                        return true;
                    }
                    if (button == 0 && !st.isMaxLevel(i) && st.gold + 1e-6 >= st.getUpgradeCost(i)) {
                        IncHotEngineImpl.sendC2SAction("buy", String.valueOf(i));
                    }
                    return true;
                }
            }
        } else if (unlocked && tab == 1) {
            int colW = 142;
            int rowH = 60;
            int gridY = startY + 16;
            for (int s = 0; s < IncPlayerState.SHOP_SLOTS; s++) {
                int cx = px + 13 + (s % 2) * (colW + 10);
                int cy = gridY + (s / 2) * (rowH + 6);
                if (inBox(lx, ly, cx, cy, colW, rowH)) {
                    if (devShift && button == 0) {
                        IncHotEngineImpl.sendC2SAction("dev_shop_slot", String.valueOf(s));
                        return true;
                    }
                    if (button == 0) {
                        IncHotEngineImpl.sendC2SAction("shop_buy_slot", String.valueOf(s));
                    }
                    return true;
                }
            }
            // Manual Refresh button
            int barY = startY + 222;
            int rw = 148;
            int rx = px + PANEL_W - rw - 14;
            if (button == 0 && inBox(lx, ly, rx, barY, rw, 22)) {
                IncHotEngineImpl.sendC2SAction("shop_refresh", "");
                return true;
            }
        } else if (unlocked && tab == 2) {
            int cardX = px + 13;
            int cardW = PANEL_W - 26;
            int cardH = 62;
            for (int i = 0; i < 3; i++) {
                int cy = startY + 10 + i * (cardH + 10);
                if (inBox(lx, ly, cardX, cy, cardW, cardH)) {
                    if (devShift) {
                        IncHotEngineImpl.sendC2SAction("dev_golem", i + "|" + (button == 0 ? 1 : -1));
                        return true;
                    }
                    if (button == 0) {
                        IncHotEngineImpl.sendC2SAction("golem_buy", String.valueOf(i));
                    }
                    return true;
                }
            }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    private static String formatMult(double v) {
        if (v < 10.0 && Math.abs(v - Math.round(v)) > 0.05) return String.format(Locale.ROOT, "%.1f", v);
        return IncPlayerState.formatBigNumber(v);
    }

    private static String formatStatTransition(IncPlayerState st, int id) {
        int lv = st.getLevel(id);
        boolean max = st.isMaxLevel(id);
        return switch (id) {
            case IncPlayerState.UPGRADE_POWER -> max
                    ? IncPlayerState.formatBigNumber(st.getPunchDamage()) + " 伤害"
                    : IncPlayerState.formatBigNumber(st.getPunchDamage()) + " -> " + IncPlayerState.formatBigNumber(st.getPunchDamageAt(lv + 1)) + " 伤害";
            case IncPlayerState.UPGRADE_SPEED -> max
                    ? String.format(Locale.ROOT, "%.1f 拳/秒", st.getBasePunchesPerSec())
                    : String.format(Locale.ROOT, "%.1f -> %.1f 拳/秒", st.getBasePunchesPerSec(), st.getPunchesPerSecAt(lv + 1));
            case IncPlayerState.UPGRADE_AOE -> max
                    ? "连锁 " + st.getAoeChainCount() + " 格"
                    : st.getAoeChainCount() + " -> " + st.getAoeChainCountAt(lv + 1) + " 格";
            case IncPlayerState.UPGRADE_CRIT -> max
                    ? String.format(Locale.ROOT, "暴%.0f%% | 金x%s", st.getCritChance() * 100.0, formatMult(st.getGoldMult()))
                    : String.format(Locale.ROOT, "金币 x%s -> x%s", formatMult(st.getGoldMult()), formatMult(st.getGoldMultAt(lv + 1)));
            case IncPlayerState.UPGRADE_MAGNET -> max
                    ? String.format(Locale.ROOT, "%.0f格 x%s", st.getMagnetRadius(), formatMult(st.getMagnetGoldBonus()))
                    : String.format(Locale.ROOT, "%.0f->%.0f格 x%s",
                            st.getMagnetRadius(), st.getMagnetRadiusAt(lv + 1),
                            formatMult(st.getMagnetGoldBonusAt(lv + 1)));
            case IncPlayerState.UPGRADE_REACH -> max
                    ? String.format(Locale.ROOT, "+%.0f 格距离", st.getExtraReach())
                    : String.format(Locale.ROOT, "+%.0f -> +%.0f 格", st.getExtraReach(), st.getExtraReachAt(lv + 1));
            default -> "";
        };
    }

    private static void drawBatteryBar(class_332 ctx, int x, int y, int w, int h, int lv, int maxLv, int skillLv) {
        int bodyW = w - 4;
        ctx.method_25294(x, y, x + bodyW, y + h, 0xFF15121A);
        ctx.method_25294(x + 1, y + 1, x + bodyW - 1, y + h - 1, 0xFF4A4254);
        ctx.method_25294(x + 2, y + 2, x + bodyW - 2, y + h - 2, 0xFF1B1722);
        ctx.method_25294(x + bodyW, y + 3, x + bodyW + 3, y + h - 3, 0xFF786B85);
        ctx.method_25294(x + bodyW, y + 4, x + bodyW + 2, y + h - 4, 0xFFB8A6C8);

        int innerX = x + 3;
        int innerY = y + 3;
        int innerW = bodyW - 6;
        int innerH = h - 6;
        int gap = (maxLv > 12) ? 1 : 2;
        float cellWf = (innerW - gap * (maxLv - 1)) / (float) maxLv;

        for (int c = 0; c < maxLv; c++) {
            int cx0 = innerX + Math.round(c * (cellWf + gap));
            int cx1 = Math.max(cx0 + 2, innerX + Math.round((c + 1) * cellWf + c * gap));
            boolean filled = c < lv;
            boolean isSkillCell = (skillLv > 0 && c + 1 == skillLv);
            if (filled) {
                int fillCol = (lv >= maxLv) ? 0xFFFFD84D : (isSkillCell ? 0xFFFFC13B : 0xFF4CE88A);
                int hiCol   = (lv >= maxLv) ? 0xFFFFF5B8 : (isSkillCell ? 0xFFFFF0A8 : 0xFFA6FFCA);
                ctx.method_25294(cx0, innerY, cx1, innerY + innerH, fillCol);
                ctx.method_25294(cx0, innerY, cx1, innerY + 1, hiCol);
            } else {
                ctx.method_25294(cx0, innerY, cx1, innerY + innerH, isSkillCell ? 0xFF423622 : 0xFF282332);
            }
            if (isSkillCell) {
                int mx = (cx0 + cx1) / 2;
                ctx.method_25294(mx - 1, y - 1, mx + 1, y + 1, filled ? 0xFFFFE570 : 0xFF9C7B32);
            }
        }
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static void drawBorder(class_332 ctx, int x, int y, int w, int h, int color) {
        ctx.method_25294(x, y, x + w, y + 1, color);
        ctx.method_25294(x, y + h - 1, x + w, y + h, color);
        ctx.method_25294(x, y, x + 1, y + h, color);
        ctx.method_25294(x + w - 1, y, x + w, y + h, color);
    }
}
