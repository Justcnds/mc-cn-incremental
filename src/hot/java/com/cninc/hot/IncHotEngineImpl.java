package com.cninc.hot;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncChunkGenerator;
import com.cninc.shell.IncHotEngine;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.class_1109;
import net.minecraft.class_1291;
import net.minecraft.class_1293;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1304;
import net.minecraft.class_1439;
import net.minecraft.class_1531;
import net.minecraft.class_1542;
import net.minecraft.class_1646;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2379;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_2394;
import net.minecraft.class_243;
import net.minecraft.class_2487;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_268;
import net.minecraft.class_2680;
import net.minecraft.class_269;
import net.minecraft.class_270;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3414;
import net.minecraft.class_3965;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_746;
import net.minecraft.class_7923;
import net.minecraft.server.MinecraftServer;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hot-reloadable core engine for Incremental World ("增量世界"):
 * - Physical spinning Gold Coin drops ("cninc:gold_coin") absorbed via Magnet/proximity
 * - 10-minute depth-stratified progression curve
 * - 5 Milestone Skills (蓄力重拳, 狂暴欧拉, 贯穿冲击波, 黄金狂潮, 黄金黑洞)
 */
public final class IncHotEngineImpl implements IncHotEngine {
    private static final class_2960 TEX_HUD_PILL = new class_2960(IncBridge.MOD_ID, "textures/gui/hud_pill.png");
    private static final class_2960 TEX_BTN_GOLD = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_gold.png");
    private static final class_3414 SND_SLIME_HIT = class_3414.method_47908(new class_2960("minecraft", "block.slime_block.hit"));
    private static final class_3414 SND_XP_ORB    = class_3414.method_47908(new class_2960("minecraft", "entity.experience_orb.pickup"));
    private static final class_3414 SND_LEVELUP   = class_3414.method_47908(new class_2960("minecraft", "entity.player.levelup"));
    private static final class_3414 SND_CRIT      = class_3414.method_47908(new class_2960("minecraft", "block.amethyst_block.hit"));
    private static final class_3414 SND_TOTEM     = class_3414.method_47908(new class_2960("minecraft", "block.beacon.activate"));

    private static final class GoldSample {
        final long timeMs;
        final double amount;
        GoldSample(long timeMs, double amount) { this.timeMs = timeMs; this.amount = amount; }
    }

    // Server-side state
    private final Map<UUID, IncPlayerState> serverStates = new ConcurrentHashMap<>();
    private final Map<UUID, Deque<GoldSample>> goldWindows = new ConcurrentHashMap<>();
    private static final class GolemAgent {
        final class_1439 entity;
        class_2338 targetPos;
        long nextAttackMs;
        GolemAgent(class_1439 entity) { this.entity = entity; }
    }

    private final Map<Long, Double> blockHpMap = new ConcurrentHashMap<>();
    private final Map<Long, Long> blockHpTouchMs = new ConcurrentHashMap<>();
    private final java.util.Set<Long> spawnedMerchantRegions = ConcurrentHashMap.newKeySet();
    private final Map<UUID, List<GolemAgent>> playerGolems = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastFloorDigMs = new ConcurrentHashMap<>();
    private int serverCleanupTicker = 0;
    private int merchantSpawnTicker = 0;

    // Client-side state
    private final IncPlayerState clientState = new IncPlayerState();
    private final IncDualHandRenderer dualHands = new IncDualHandRenderer();
    private final IncWorldFxRenderer worldFx = new IncWorldFxRenderer();
    private double smoothGold = 0.0;
    private long nextAutoPunchMs = 0L;
    private int pitchCombo = 0;
    private long lastCoinSoundMs = 0L;
    private long lastHitSoundMs = 0L;

    public IncPlayerState getClientState() {
        return clientState;
    }

    @Override
    public void onHotLoaded(String reason) {
        IncConfig.get();
        loadServerProgress();
        System.out.println("[CnInc] Hot engine loaded (" + reason + ")");
    }

    @Override
    public void onHotUnloading() {
        saveServerProgress();
        worldFx.clearAll();
    }

    @Override
    public void forceCleanupOnDisable(MinecraftServer server) {
        blockHpMap.clear();
        blockHpTouchMs.clear();
        for (List<GolemAgent> list : playerGolems.values()) {
            for (GolemAgent g : list) {
                if (g != null && g.entity != null && g.entity.method_5805()) g.entity.method_31472();
            }
        }
        playerGolems.clear();
        if (server != null) {
            class_1291 nv = class_7923.field_41174.method_10223(new class_2960("minecraft", "night_vision"));
            if (nv != null) {
                for (class_3222 p : server.method_3760().method_14571()) {
                    p.method_6016(nv);
                }
            }
        }
        worldFx.clearAll();
    }

    // -------------------------------------------------------------------------
    // Client Input & Auto-Ora Loop
    // -------------------------------------------------------------------------

    @Override
    public boolean onClientAttackBlock(class_2338 pos, class_2350 side) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1687 == null) return false;
        if (mc.field_1724.method_7325()) return false;
        fireClientPunch(pos);
        return true;
    }

    @Override
    public boolean onClientContinueBreaking(class_2338 pos, class_2350 side) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1687 == null) return false;
        if (mc.field_1724.method_7325()) return false;
        long now = System.currentTimeMillis();
        if (now >= nextAutoPunchMs) {
            fireClientPunch(pos);
        }
        return true;
    }

    private void fireClientPunch(class_2338 pos) {
        long now = System.currentTimeMillis();
        double cps = Math.max(1.0, clientState.getPunchesPerSec());
        long intervalMs = Math.max(20L, Math.round(1000.0 / cps));
        nextAutoPunchMs = now + intervalMs;

        dualHands.triggerNextPunch();
        sendC2SAction("punch", String.valueOf(pos.method_10063()));
    }

    @Override
    public void onClientTick() {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1687 == null) return;

        while (IncBridge.KEY_UPGRADE != null && IncBridge.KEY_UPGRADE.method_1436()) {
            if (mc.field_1755 == null) {
                mc.method_1507(createUpgradeScreen(null));
            }
        }

        double diff = clientState.gold - smoothGold;
        if (Math.abs(diff) < 0.5) {
            smoothGold = clientState.gold;
        } else {
            smoothGold += diff * 0.28;
        }

        if (mc.field_1755 == null && !mc.field_1724.method_7325() && mc.field_1690.field_1886.method_1434()) {
            long now = System.currentTimeMillis();
            if (now >= nextAutoPunchMs) {
                class_239 hit = mc.field_1765;
                // Always fall back to block-only raycast when crosshair hits an entity (e.g., Mini Iron Golem) or misses!
                if (hit == null || hit.method_17783() != class_239.class_240.field_1332) {
                    hit = mc.field_1724.method_5745(4.5 + clientState.getExtraReach(), 1.0f, false);
                }
                if (hit != null && hit.method_17783() == class_239.class_240.field_1332) {
                    class_3965 bhr = (class_3965) hit;
                    class_2338 pos = bhr.method_17777();
                    if (!mc.field_1687.method_8320(pos).method_26215()) {
                        fireClientPunch(pos);
                    }
                }
            }
        }
    }

    @Override
    public boolean renderDualHandsFirstPerson(float tickDelta, class_4587 matrices, class_4597.class_4598 consumers,
                                              class_746 player, int light) {
        return dualHands.renderBothHands(tickDelta, matrices, consumers, player, light, clientState.getPunchesPerSec());
    }

    @Override
    public void renderWorldFx(WorldRenderContext ctx) {
        worldFx.render(ctx);
    }

    // -------------------------------------------------------------------------
    // Pixel-Art 3:4 Centered Top HUD + Active Skill Buff Bars
    // -------------------------------------------------------------------------

    @Override
    public void renderHudOverlay(class_332 ctx, float tickDelta) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1772 == null) return;
        if (mc.field_1690.field_1842) return;

        class_327 font = mc.field_1772;
        int sw = mc.method_22683().method_4486();
        int sh = mc.method_22683().method_4502();
        int cx = sw / 2;
        long now = System.currentTimeMillis();

        // Keep top HUD compact inside a 3:4 vertical crop (width <= 0.65 * height)
        float hudScale = Math.max(0.65f, Math.min(1.0f, (sh * 0.65f) / 156.0f));
        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416(cx, 6f, 0f);
        ctx.method_51448().method_22905(hudScale, hudScale, 1f);
        ctx.method_51448().method_46416(-cx, -6f, 0f);

        String goldStr = IncPlayerState.formatBigNumber(smoothGold);
        String rateStr = "+" + IncPlayerState.formatBigNumber(clientState.goldPerSec) + "/s";
        boolean canBuy = clientState.canAffordAny();

        int pillW = 156;
        int pillH = 38;
        int x0 = cx - pillW / 2;
        int y0 = 8;

        ctx.method_25290(TEX_HUD_PILL, x0, y0, 0f, 0f, pillW, pillH, pillW, pillH);

        int textCx = x0 + 92;
        ctx.method_25300(font, goldStr + " 金币", textCx, y0 + 8, 0xFFFFE570);
        ctx.method_25300(font, rateStr, textCx, y0 + 21, 0xFF8CE99A);

        int nextY = y0 + pillH + 3;

        if (canBuy) {
            String keyLabel = (IncBridge.KEY_UPGRADE != null)
                    ? IncBridge.KEY_UPGRADE.method_16007().getString()
                    : "U";
            String tip = "工作台 / [" + keyLabel + "] 升级";
            int bw = Math.max(106, font.method_1727(tip) + 18);
            int bh = 18;
            int bx = cx - bw / 2;
            ctx.method_25293(TEX_BTN_GOLD, bx, nextY, bw, bh, 0f, 0f, 78, 24, 78, 24);
            ctx.method_25300(font, tip, cx, nextY + 5, 0xFFFFFBE0);
        }
        ctx.method_51448().method_22909();

        // Bottom Skill Status & Active Buff Bars — cleanly positioned right ABOVE the 5-slot Trinket Hotbar!
        renderBottomSkillsHud(ctx, font, cx, sh, now);
    }

    private void renderBottomSkillsHud(class_332 ctx, class_327 font, int cx, int sh, long now) {
        int curY = sh - 34; // directly above the 26px Trinket Bar (which sits at sh - 30 .. sh - 4)

        // 1. Unlocked Milestone Skill Badges Row (compact pills right above the 5-slot Trinket Bar!)
        List<String> badges = new ArrayList<>();
        if (clientState.hasPowerSkill())  badges.add("重拳 " + clientState.powerHits + "/10");
        if (clientState.hasSpeedSkill() && !clientState.isFrenzyActive(now)) badges.add("狂暴 " + clientState.frenzyHits + "/30");
        if (clientState.hasAoeSkill())    badges.add("冲击 " + clientState.aoeBreaks + "/25");
        if (clientState.hasCritSkill() && !clientState.isGoldRushActive(now)) badges.add("狂潮 " + clientState.critStreak + "/5");
        if (clientState.hasMagnetSkill()) badges.add("黑洞 +50%");

        if (!badges.isEmpty()) {
            int gap = 4;
            int totalW = 0;
            int[] widths = new int[badges.size()];
            for (int i = 0; i < badges.size(); i++) {
                widths[i] = font.method_1727(badges.get(i)) + 10;
                totalW += widths[i];
                if (i > 0) totalW += gap;
            }
            int bx = cx - totalW / 2;
            int by = curY - 14;
            for (int i = 0; i < badges.size(); i++) {
                int w = widths[i];
                ctx.method_25294(bx, by, bx + w, by + 13, 0xCC1E1824);
                ctx.method_25294(bx, by, bx + w, by + 1, 0xFFD9A634);
                ctx.method_25294(bx, by + 12, bx + w, by + 13, 0xFF7A5616);
                ctx.method_25300(font, badges.get(i), bx + w / 2, by + 3, 0xFFFFEAB0);
                bx += w + gap;
            }
            curY = by - 3;
        }

        // 2. Active Buff Countdown Bars (Frenzy x2 / Gold Rush x2.5) stacked cleanly right above badges!
        if (clientState.isFrenzyActive(now)) {
            double rem = (clientState.frenzyEndMs - now) / 1000.0;
            String label = String.format(Locale.ROOT, "⚡ 狂暴欧拉 攻速x2 (%.1fs)", rem);
            int bw = Math.max(128, font.method_1727(label) + 16);
            int bx = cx - bw / 2;
            int by = curY - 15;
            ctx.method_25294(bx, by, bx + bw, by + 15, 0xDD4C1D08);
            int fillW = (int) Math.round(bw * Math.max(0.0, Math.min(1.0, rem / 5.0)));
            ctx.method_25294(bx, by + 13, bx + fillW, by + 15, 0xFFFF7A26);
            ctx.method_25300(font, label, cx, by + 3, 0xFFFFE0A3);
            curY = by - 3;
        }

        if (clientState.isGoldRushActive(now)) {
            double rem = (clientState.goldRushEndMs - now) / 1000.0;
            String label = String.format(Locale.ROOT, "★ 黄金狂潮 金币x2.5 (%.1fs)", rem);
            int bw = Math.max(128, font.method_1727(label) + 16);
            int bx = cx - bw / 2;
            int by = curY - 15;
            ctx.method_25294(bx, by, bx + bw, by + 15, 0xDD4A3806);
            int fillW = (int) Math.round(bw * Math.max(0.0, Math.min(1.0, rem / 6.0)));
            ctx.method_25294(bx, by + 13, bx + fillW, by + 15, 0xFFFFD84D);
            ctx.method_25300(font, label, cx, by + 3, 0xFFFFF5B8);
        }
    }

    // -------------------------------------------------------------------------
    // Server Tick: Physical Coin Magnet Suction & Absorption + Item Magnet
    // -------------------------------------------------------------------------

    @Override
    public void onServerTick(MinecraftServer server) {
        if (server == null) return;
        long now = System.currentTimeMillis();

        for (class_3222 player : server.method_3760().method_14571()) {
            if (player.method_7325()) continue;
            UUID uid = player.method_5667();
            IncPlayerState st = getOrCreateState(uid);
            double magnetRad = st.getMagnetRadius(); // 0.0 at Lv.0 (walk-over only!), 4.0..50.0 at Lv.1+
            double scanRad = Math.max(1.8, magnetRad);
            class_3218 world = player.method_51469();
            class_238 box = player.method_5829().method_1014(scanRad);
            List<class_1542> items = world.method_8390(class_1542.class, box, e -> e != null && e.method_5805());

            double px = player.method_23317();
            double py = player.method_23318() + 0.85;
            double pz = player.method_23321();
            boolean absorbedAnyCoin = false;

            for (class_1542 item : items) {
                class_1799 stack = item.method_6983();
                boolean isCoin = (IncBridge.GOLD_COIN_ITEM != null && stack.method_7909() == IncBridge.GOLD_COIN_ITEM);

                double dx = px - item.method_23317();
                double dy = py - item.method_23318();
                double dz = pz - item.method_23321();
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

                if (isCoin) {
                    class_2487 nbt = stack.method_7969();
                    long spawnMs = (nbt != null && nbt.method_10545("cninc_spawn_ms")) ? nbt.method_10537("cninc_spawn_ms") : 0L;
                    long ageMs = now - spawnMs;
                    // Let coin visibly pop out & bounce on the ground for 420ms before magnet/pickup!
                    if (ageMs < 420L) continue;

                    if (dist <= 1.35) {
                        // Absorb physical Gold Coin! Never clogs inventory!
                        double baseVal = (nbt != null && nbt.method_10545("cninc_gold")) ? nbt.method_10574("cninc_gold") : 1.0;
                        boolean vortex = (nbt != null && nbt.method_10577("cninc_vortex"));
                        double mult = st.getMagnetGoldBonus() * ((st.hasMagnetSkill() && vortex) ? 1.5 : 1.0);
                        double gained = Math.max(1.0, Math.round(baseVal * mult));

                        double ix = (nbt != null && nbt.method_10545("cninc_ox")) ? nbt.method_10574("cninc_ox") : item.method_23317();
                        double iy = (nbt != null && nbt.method_10545("cninc_oy")) ? nbt.method_10574("cninc_oy") : (item.method_23318() + 0.35);
                        double iz = (nbt != null && nbt.method_10545("cninc_oz")) ? nbt.method_10574("cninc_oz") : item.method_23321();
                        item.method_31472(); // discard coin entity

                        st.gold += gained;
                        recordGoldGain(uid, now, gained);
                        st.goldPerSec = computeGoldPerSec(uid, now);
                        absorbedAnyCoin = true;

                        sendS2CFx(player, String.format(Locale.ROOT, "coin|%.2f|%.2f|%.2f|%.1f", ix, iy, iz, gained));
                    } else if (magnetRad > 0.5 && dist <= magnetRad) {
                        if (dist >= 3.2) {
                            stack.method_7948().method_10556("cninc_vortex", true);
                        }
                        double pullSpeed = Math.min(1.35, 0.36 + st.getLevel(IncPlayerState.UPGRADE_MAGNET) * 0.08 + (1.0 - dist / magnetRad) * 0.50);
                        class_243 cur = item.method_18798();
                        item.method_18800(
                                cur.field_1352 * 0.35 + (dx / dist) * pullSpeed * 0.65,
                                cur.field_1351 * 0.35 + (dy / dist) * pullSpeed * 0.65,
                                cur.field_1350 * 0.35 + (dz / dist) * pullSpeed * 0.65
                        );
                    }
                }
            }

            if (absorbedAnyCoin) {
                sendS2CSync(player, st);
            }
        }

        if (++serverCleanupTicker >= 10) {
            serverCleanupTicker = 0;
            class_1291 nv = class_7923.field_41174.method_10223(new class_2960("minecraft", "night_vision"));
            for (class_3222 player : server.method_3760().method_14571()) {
                // Permanent silent Night Vision (duration 400 ticks -> zero flicker, zero particles, zero HUD icon!)
                if (nv != null) {
                    player.method_6092(new class_1293(nv, 400, 0, true, false, false));
                }
                UUID uid = player.method_5667();
                IncPlayerState st = getOrCreateState(uid);
                double prevGps = st.goldPerSec;
                double nextGps = computeGoldPerSec(uid, now);
                st.goldPerSec = nextGps;
                // Auto-refresh 3-minute rotating Trinket Shop!
                boolean shopRolled = false;
                if (st.shopNextRefreshMs <= 0L || now >= st.shopNextRefreshMs) {
                    st.rollFreshShop(now);
                    shopRolled = true;
                }
                boolean gearChanged = syncGearFromInventory(player, st);
                if (gearChanged || shopRolled || Math.abs(nextGps - prevGps) > 0.5) {
                    sendS2CSync(player, st);
                }
            }
            if (blockHpTouchMs.size() > 512) {
                blockHpTouchMs.entrySet().removeIf(e -> {
                    if (now - e.getValue() > 45_000L) {
                        blockHpMap.remove(e.getKey());
                        return true;
                    }
                    return false;
                });
            }
        }

        // Tick autonomous Copper Golems ("铜傀儡") for every player!
        tickCopperGolems(server, now);

        // Every 40 ticks (2s): dedup & naturally spawn max 1 Incremental Merchant per 128x128 region!
        if (++merchantSpawnTicker >= 40) {
            merchantSpawnTicker = 0;
            tickMerchantSpawningAndAura(server);
        }
    }

    private void tickCopperGolems(MinecraftServer server, long now) {
        IncConfig cfg = IncConfig.get();
        for (class_3222 player : server.method_3760().method_14571()) {
            if (player.method_7325()) continue;
            UUID uid = player.method_5667();
            IncPlayerState st = getOrCreateState(uid);
            List<GolemAgent> list = playerGolems.computeIfAbsent(uid, k -> new ArrayList<>());
            class_3218 world = player.method_51469();

            // Remove dead/unloaded golems
            list.removeIf(g -> g == null || g.entity == null || !g.entity.method_5805() || g.entity.method_37908() != world);

            // Trim excess if reset
            while (list.size() > st.golemCount) {
                GolemAgent removed = list.remove(list.size() - 1);
                if (removed != null && removed.entity != null && removed.entity.method_5805()) removed.entity.method_31472();
            }

            // Clean up any leftover legacy ArmorStand copper golems if present
            for (class_1531 oldStand : world.method_8390(class_1531.class, player.method_5829().method_1014(48.0),
                    e -> e != null && e.method_5805() && e.method_5752().contains("cninc_copper_golem"))) {
                oldStand.method_31472();
            }

            // Ensure zero-collision scoreboard team so Mini Iron Golems NEVER push the player!
            class_268 noCollideTeam = ensureNoCollideTeam(server);
            if (noCollideTeam != null) {
                server.method_3845().method_1172(player.method_5820(), noCollideTeam);
            }

            int desiredGolems = Math.min(st.golemCount, st.getEffectiveGolemCap());
            while (list.size() > desiredGolems) {
                GolemAgent removed = list.remove(list.size() - 1);
                if (removed != null && removed.entity != null && removed.entity.method_5805()) removed.entity.method_31472();
            }

            if (desiredGolems <= 0) continue;

            double dmg = st.getGolemDamage();
            double cps = Math.max(0.5, st.getGolemSpeed());
            long intervalMs = Math.max(40L, Math.round(1000.0 / cps));
            double max20SecHp = dmg * cps * 20.0;
            double goldRushMult = st.isGoldRushActive(now) ? 2.5 : 1.0;

            class_2338 pPos = player.method_24515();
            int floorY = pPos.method_10264() - 1;
            boolean allowFloorDig = (now - lastFloorDigMs.getOrDefault(uid, 0L)) < 4000L;
            java.util.Set<Long> claimed = new java.util.HashSet<>();
            for (GolemAgent g : list) {
                if (g.targetPos != null) claimed.add(g.targetPos.method_10063());
            }

            // Only spawn missing golems when there IS a 20s-breakable block nearby (disappear cleanly when idle!)
            while (list.size() < desiredGolems) {
                class_2338 firstTarget = find20SecBreakableBlock(world, pPos, max20SecHp, cfg, claimed, allowFloorDig);
                if (firstTarget == null) break;
                class_1439 ent = spawnMiniIronGolem(world, firstTarget.method_10263() + 0.5, firstTarget.method_10264() + 0.1, firstTarget.method_10260() + 0.5);
                if (ent != null) {
                    if (noCollideTeam != null) {
                        server.method_3845().method_1172(ent.method_5820(), noCollideTeam);
                    }
                    GolemAgent ga = new GolemAgent(ent);
                    ga.targetPos = firstTarget;
                    claimed.add(firstTarget.method_10063());
                    list.add(ga);
                } else break;
            }
            if (list.isEmpty()) continue;

            for (int i = list.size() - 1; i >= 0; i--) {
                GolemAgent ga = list.get(i);
                class_1439 ent = ga.entity;
                ent.field_5960 = true;
                if (noCollideTeam != null) {
                    server.method_3845().method_1172(ent.method_5820(), noCollideTeam);
                }

                // Validate existing locked target
                if (ga.targetPos != null) {
                    class_2680 curBs = world.method_8320(ga.targetPos);
                    double distToPlayerSq = ga.targetPos.method_10262(pPos);
                    boolean violatesFloor = (!allowFloorDig && ga.targetPos.method_10264() <= floorY);
                    if (curBs.method_26215() || distToPlayerSq > 11.0 * 11.0 || violatesFloor) {
                        claimed.remove(ga.targetPos.method_10063());
                        ga.targetPos = null;
                    }
                }

                // Pick next 20s-breakable block; if NONE exists, DISAPPEAR instead of hovering around player!
                if (ga.targetPos == null) {
                    class_2338 nextTarget = find20SecBreakableBlock(world, pPos, max20SecHp, cfg, claimed, allowFloorDig);
                    if (nextTarget != null) {
                        ga.targetPos = nextTarget;
                        claimed.add(nextTarget.method_10063());
                    } else {
                        ent.method_31472();
                        list.remove(i);
                        continue;
                    }
                }

                if (ga.targetPos != null) {
                    double tx = ga.targetPos.method_10263() + 0.5;
                    double ty = ga.targetPos.method_10264() + 0.05;
                    double tz = ga.targetPos.method_10260() + 0.5;
                    double ox = player.method_23317() - tx;
                    double oz = player.method_23321() - tz;
                    double olen = Math.sqrt(ox * ox + oz * oz);
                    // Stand to the SIDE of the target block (perpendicular to player's line of sight) so it doesn't block view!
                    double sideSign = ((i % 2) == 0) ? 1.0 : -1.0;
                    double standX = tx + (olen > 0.1 ? (-oz / olen) * 0.90 * sideSign : 0.90 * sideSign);
                    double standZ = tz + (olen > 0.1 ? (ox / olen) * 0.90 * sideSign : 0.0);
                    double standY = Math.max(ty, player.method_23318());

                    double gx = ent.method_23317();
                    double gy = ent.method_23318();
                    double gz = ent.method_23321();
                    double mx = gx + (standX - gx) * 0.25;
                    double my = gy + (standY - gy) * 0.25;
                    double mz = gz + (standZ - gz) * 0.25;
                    float yaw = (float) (Math.toDegrees(Math.atan2(tz - mz, tx - mx)) - 90.0);
                    ent.method_5808(mx, my, mz, yaw, 0f);

                    if (now >= ga.nextAttackMs) {
                        ga.nextAttackMs = now + intervalMs;
                        world.method_8421(ent, (byte) 4);
                        class_2680 bs = world.method_8320(ga.targetPos);
                        if (!bs.method_26215()) {
                            long key = ga.targetPos.method_10063();
                            double maxHp = computeBlockHpAt(bs, ga.targetPos.method_10264(), cfg);
                            double hp = blockHpMap.computeIfAbsent(key, k -> maxHp);
                            hp -= dmg;
                            if (hp <= 0.0) {
                                blockHpMap.remove(key);
                                blockHpTouchMs.remove(key);
                                world.method_8651(ga.targetPos, cfg.keepBlockDrops, player);
                                st.blocksBroken++;
                                double coinVal = Math.max(1.0, Math.round(IncPlayerState.computeBlockBaseGold(bs) * st.getGoldMult() * cfg.paceMultiplier * goldRushMult));
                                List<class_2338> single = List.of(ga.targetPos);
                                spawnPhysicalGoldCoins(world, single, coinVal);
                                sendS2CFx(player, String.format(Locale.ROOT, "break|%d|%d|%d|%.1f|0",
                                        ga.targetPos.method_10263(), ga.targetPos.method_10264(), ga.targetPos.method_10260(), dmg));
                                claimed.remove(key);
                                ga.targetPos = null;
                            } else {
                                blockHpMap.put(key, hp);
                                blockHpTouchMs.put(key, now);
                                double dmgRatio = Math.max(0.05, Math.min(1.0, 1.0 - (hp / Math.max(1.0, maxHp))));
                                sendS2CFx(player, String.format(Locale.ROOT, "hit|%d|%d|%d|%.1f|0|%.2f",
                                        ga.targetPos.method_10263(), ga.targetPos.method_10264(), ga.targetPos.method_10260(), dmg, dmgRatio));
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Scans near the player (radius 6) for a solid block whose remaining HP is breakable within 20 seconds!
     */
    private class_2338 find20SecBreakableBlock(class_3218 world, class_2338 origin, double max20SecHp,
                                               IncConfig cfg, java.util.Set<Long> claimed, boolean allowFloorDig) {
        class_2338 best = null;
        double bestDistSq = Double.MAX_VALUE;
        int minDy = allowFloorDig ? -1 : 0; // Never mine the floor plane beneath feet unless player is digging the floor!
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                for (int dy = 2; dy >= minDy; dy--) {
                    if (dx == 0 && dz == 0 && dy <= 0) continue; // never dig directly under player's feet
                    class_2338 p = origin.method_10069(dx, dy, dz);
                    long key = p.method_10063();
                    if (claimed.contains(key)) continue;

                    class_2680 bs = world.method_8320(p);
                    if (bs.method_26215() || !bs.method_26227().method_15769()) continue;

                    // Require exposed surface (at least 1 air neighbor) so golems mine visible blocks!
                    if (!world.method_8320(p.method_10084()).method_26215()
                            && !world.method_8320(p.method_10095()).method_26215()
                            && !world.method_8320(p.method_10072()).method_26215()
                            && !world.method_8320(p.method_10078()).method_26215()
                            && !world.method_8320(p.method_10067()).method_26215()) {
                        continue;
                    }

                    double remHp = blockHpMap.getOrDefault(key, computeBlockHpAt(bs, p.method_10264(), cfg));
                    if (remHp <= max20SecHp) {
                        double dSq = dx * dx + dy * dy + dz * dz;
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static class_268 ensureNoCollideTeam(MinecraftServer server) {
        try {
            class_269 sb = server.method_3845();
            class_268 team = sb.method_1153("cninc_nocollide");
            if (team == null) {
                team = sb.method_1171("cninc_nocollide");
            }
            class_270.class_271 never = class_270.class_271.method_1210("never");
            if (never != null && team.method_1203() != never) {
                team.method_1145(never);
            }
            return team;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static class_1439 spawnMiniIronGolem(class_3218 world, double x, double y, double z) {
        class_1439 golem = class_1299.field_6147.method_5883(world);
        if (golem == null) return null;
        golem.method_5808(x, y, z, 0f, 0f);
        golem.field_5960 = true;  // noClip = true (no block/entity collision pushing!)
        golem.method_5977(true);  // disable vanilla AI so our 20s mining AI drives it cleanly
        golem.method_5684(true);  // invulnerable
        golem.method_5803(true);  // silent
        golem.method_5971();      // persistent
        golem.method_5780("cninc_mini_golem");
        golem.method_5665(class_2561.method_43470("§f⚙ 小铁傀儡"));
        golem.method_5880(true);
        world.method_8649(golem);
        return golem;
    }

    private boolean syncGearFromInventory(class_3222 player, IncPlayerState st) {
        int spd = 0, dmg = 0, chain = 0, goldPct = 0, critPct = 0, reach = 0, mag = 0, gCap = 0, gDmg = 0;
        double critMult = 0.0;

        // ONLY the 5 active Hotbar slots (0..4) activate Trinket effects, and ALL 5 slots stack 100%!
        for (int slot = 0; slot < 5; slot++) {
            class_1799 stack = player.method_31548().method_5438(slot);
            if (stack.method_7960()) continue;
            int idx = IncBridge.getTrinketIndex(stack.method_7909());
            if (idx < 0) continue;

            if (idx <= 4) {
                spd += IncPlayerState.GAUNTLET_SPEED_PCT[idx];
            } else if (idx <= 9) {
                dmg += IncPlayerState.PICKAXE_DAMAGE_PCT[idx - 5];
            } else if (idx <= 12) {
                chain += (idx == 10 ? 2 : (idx == 11 ? 4 : 8));
            } else if (idx <= 15) {
                goldPct += (idx == 13 ? 30 : (idx == 14 ? 80 : 180));
            } else if (idx <= 18) {
                int t = idx - 16;
                critPct += (t == 0 ? 8 : (t == 1 ? 15 : 25));
                critMult += (t == 0 ? 0.8 : (t == 1 ? 1.8 : 3.5));
            } else if (idx <= 21) {
                int t = idx - 19;
                reach += (t == 0 ? 2 : (t == 1 ? 4 : 7));
                mag += (t == 0 ? 6 : (t == 1 ? 14 : 26));
            } else if (idx <= 24) {
                int t = idx - 22;
                gCap += (t + 1);
                gDmg += (t == 0 ? 50 : (t == 1 ? 120 : 250));
            }
        }

        boolean changed = (spd != st.gearSpeedPct) || (dmg != st.gearDamagePct)
                || (chain != st.gearChainBonus) || (goldPct != st.gearGoldPct)
                || (critPct != st.gearCritChancePct) || (Math.abs(critMult - st.gearCritMultBonus) > 1e-4)
                || (reach != st.gearReachBonus) || (mag != st.gearMagnetBonus)
                || (gCap != st.gearGolemCapBonus) || (gDmg != st.gearGolemDmgPct);
        st.gearSpeedPct = spd;
        st.gearDamagePct = dmg;
        st.gearChainBonus = chain;
        st.gearGoldPct = goldPct;
        st.gearCritChancePct = critPct;
        st.gearCritMultBonus = critMult;
        st.gearReachBonus = reach;
        st.gearMagnetBonus = mag;
        st.gearGolemCapBonus = gCap;
        st.gearGolemDmgPct = gDmg;
        return changed;
    }

    private void tickMerchantSpawningAndAura(MinecraftServer server) {
        // Shop is now integrated cleanly into the Upgrade Panel! Auto-clean any legacy world Merchant NPCs.
        for (class_3222 player : server.method_3760().method_14571()) {
            class_3218 world = player.method_51469();
            class_238 wideBox = player.method_5829().method_1014(96.0);
            for (class_1646 v : world.method_8390(class_1646.class, wideBox, e -> e != null && e.method_5805())) {
                if (v.method_5752().contains(IncBridge.MERCHANT_TAG)
                        || (v.method_5797() != null && v.method_5797().getString().contains("增量商贩"))) {
                    v.method_31472();
                }
            }
        }
    }

    private static boolean playerHasPortableMerchant(class_3222 player) {
        if (IncBridge.PORTABLE_MERCHANT_ITEM == null) return false;
        int n = player.method_31548().method_5439();
        for (int i = 0; i < n; i++) {
            if (player.method_31548().method_5438(i).method_7909() == IncBridge.PORTABLE_MERCHANT_ITEM) return true;
        }
        return false;
    }

    private static void spawnIncrementalMerchant(class_3218 world, double x, double y, double z) {
        class_1646 v = class_1299.field_6077.method_5883(world);
        if (v == null) return;
        v.method_5808(x, y, z, (float) (Math.random() * 360.0), 0f);
        v.method_5780(IncBridge.MERCHANT_TAG);
        v.method_5665(class_2561.method_43470("§6✦ 增量商贩 ✦"));
        v.method_5880(true);
        v.method_5684(true); // invulnerable
        v.method_5971();     // persistent

        // Distinct royal golden look: Golden Crown + Golden Chestplate + holding Gold Coin!
        class_1792 gHelm = class_7923.field_41178.method_10223(new class_2960("minecraft", "golden_helmet"));
        class_1792 gChest = class_7923.field_41178.method_10223(new class_2960("minecraft", "golden_chestplate"));
        v.method_5673(class_1304.method_5924("head"), new class_1799(gHelm, 1));
        v.method_5673(class_1304.method_5924("chest"), new class_1799(gChest, 1));
        if (IncBridge.GOLD_COIN_ITEM != null) {
            v.method_5673(class_1304.method_5924("mainhand"), new class_1799(IncBridge.GOLD_COIN_ITEM, 1));
        }
        world.method_8649(v);
    }

    // -------------------------------------------------------------------------
    // Server Action Receiver ("punch", "buy", "reset", "req_sync")
    // -------------------------------------------------------------------------

    @Override
    public void onServerReceiveAction(class_3222 player, String action, String payload) {
        if (player == null || action == null) return;
        UUID uid = player.method_5667();
        IncPlayerState st = getOrCreateState(uid);

        switch (action) {
            case "req_sync" -> {
                syncGearFromInventory(player, st);
                sendS2CSync(player, st);
            }
            case "punch" -> handleServerPunch(player, st, payload);
            case "buy" -> handleServerBuy(player, st, payload);
            case "shop_buy_slot" -> handleShopBuySlot(player, st, payload);
            case "shop_refresh" -> handleShopManualRefresh(player, st);
            case "golem_buy" -> handleGolemBuy(player, st, payload);
            case "dev_upgrade" -> handleDevUpgrade(player, st, payload);
            case "dev_golem" -> handleDevGolem(player, st, payload);
            case "dev_shop_slot" -> handleDevShopSlot(player, st, payload);
            case "host_cfg" -> handleHostConfigSync(player, payload);
            case "reset" -> {
                st.reset();
                goldWindows.remove(uid);
                blockHpMap.clear();
                blockHpTouchMs.clear();
                saveServerProgress();
                sendS2CSync(player, st);
                sendS2CFx(player, "reset");
            }
            default -> {}
        }
    }

    private void handleServerPunch(class_3222 player, IncPlayerState st, String payload) {
        long posLong;
        try {
            posLong = Long.parseLong(payload.trim());
        } catch (Throwable t) {
            return;
        }
        class_3218 world = player.method_51469();
        class_2338 center = class_2338.method_10092(posLong);

        double distSq = player.method_5649(center.method_10263() + 0.5, center.method_10264() + 0.5, center.method_10260() + 0.5);
        double maxReach = 6.0 + st.getExtraReach() + 2.5;
        if (distSq > maxReach * maxReach) return;

        IncConfig cfg = IncConfig.get();
        long now = System.currentTimeMillis();
        boolean stateChanged = false;

        // Skill 2: 【狂暴欧拉】 (Speed Lv.5+: 30 hits -> 5s attack speed x2!)
        if (st.hasSpeedSkill() && !st.isFrenzyActive(now)) {
            st.frenzyHits++;
            stateChanged = true;
            if (st.frenzyHits >= 30) {
                st.frenzyHits = 0;
                st.frenzyEndMs = now + 5000L;
                sendS2CFx(player, "skill|frenzy");
            }
        }

        // Skill 1: 【蓄力重拳】 (Power Lv.6+: every 10th punch deals 10x damage + forced crit!)
        boolean heavySlam = false;
        if (st.hasPowerSkill()) {
            st.powerHits++;
            stateChanged = true;
            if (st.powerHits >= 10) {
                st.powerHits = 0;
                heavySlam = true;
            }
        }

        boolean crit = heavySlam || (Math.random() < st.getCritChance());
        double dmg = st.getPunchDamage() * (crit ? st.getCritMult() : 1.0) * (heavySlam ? 10.0 : 1.0);

        // Skill 4: 【黄金狂潮】 (Crit Lv.5+: 5 crits -> 6s Gold Rush x2.5 coin value!)
        if (crit && st.hasCritSkill() && !st.isGoldRushActive(now)) {
            st.critStreak++;
            stateChanged = true;
            if (st.critStreak >= 5) {
                st.critStreak = 0;
                st.goldRushEndMs = now + 6000L;
                sendS2CFx(player, "skill|goldrush");
            }
        }

        int floorY = player.method_24515().method_10264() - 1;
        boolean miningFloor = (center.method_10264() <= floorY);
        if (miningFloor) {
            lastFloorDigMs.put(player.method_5667(), now);
        }

        int chainCount = st.getAoeChainCount();
        List<class_2338> targets = new ArrayList<>();
        if (chainCount <= 1) {
            class_2680 bs = world.method_8320(center);
            if (!bs.method_26215() && bs.method_26227().method_15769()) {
                targets.add(center);
            }
        } else {
            // Search a tight bounding cube big enough to collect exact nearest `chainCount` solid blocks
            // Floor-plane lock: if player is NOT mining the floor (center.y > floorY), NEVER chain into floor (p.y <= floorY)!
            // If player IS mining the floor (center.y <= floorY), chain along that floor plane (p.y == center.y) cleanly!
            int searchRad = (chainCount <= 4) ? 1 : ((chainCount <= 18) ? 2 : 3);
            for (int dx = -searchRad; dx <= searchRad; dx++) {
                for (int dy = -searchRad; dy <= searchRad; dy++) {
                    for (int dz = -searchRad; dz <= searchRad; dz++) {
                        class_2338 p = center.method_10069(dx, dy, dz);
                        if (!miningFloor && p.method_10264() <= floorY) continue;
                        if (miningFloor && p.method_10264() != center.method_10264()) continue;
                        class_2680 bs = world.method_8320(p);
                        if (!bs.method_26215() && bs.method_26227().method_15769()) {
                            targets.add(p);
                        }
                    }
                }
            }
            targets.sort(Comparator.comparingDouble(p -> p.method_10262(center)));
            if (targets.size() > chainCount) {
                targets = targets.subList(0, chainCount);
            }
        }

        if (targets.isEmpty()) return;

        double goldRushMult = st.isGoldRushActive(now) ? 2.5 : 1.0;
        List<class_2338> brokenPositions = new ArrayList<>();
        double totalCoinValue = 0.0;
        int fxSent = 0;

        for (class_2338 p : targets) {
            class_2680 bs = world.method_8320(p);
            if (bs.method_26215()) continue;

            long key = p.method_10063();
            double maxHp = computeBlockHpAt(bs, p.method_10264(), cfg);
            double hp = blockHpMap.computeIfAbsent(key, k -> maxHp);
            hp -= dmg;

            if (hp <= 0.0) {
                blockHpMap.remove(key);
                blockHpTouchMs.remove(key);
                world.method_8651(p, cfg.keepBlockDrops, player);
                st.blocksBroken++;
                brokenPositions.add(p);

                double g = Math.max(1.0, Math.round(IncPlayerState.computeBlockBaseGold(bs) * st.getGoldMult() * cfg.paceMultiplier * goldRushMult));
                totalCoinValue += g;

                if (fxSent < 10) {
                    sendS2CFx(player, String.format(Locale.ROOT, "break|%d|%d|%d|%.1f|%d",
                            p.method_10263(), p.method_10264(), p.method_10260(), dmg, crit ? 1 : 0));
                    fxSent++;
                }
            } else {
                blockHpMap.put(key, hp);
                blockHpTouchMs.put(key, now);
                if (fxSent < 12) {
                    double dmgRatio = Math.max(0.05, Math.min(1.0, 1.0 - (hp / Math.max(1.0, maxHp))));
                    sendS2CFx(player, String.format(Locale.ROOT, "hit|%d|%d|%d|%.1f|%d|%.2f",
                            p.method_10263(), p.method_10264(), p.method_10260(), dmg, crit ? 1 : 0, dmgRatio));
                    fxSent++;
                }
            }
        }

        // Skill 3: 【贯穿冲击波】 (AoE Lv.3+: every 25 broken blocks drills a 6-block beam forward!)
        if (!brokenPositions.isEmpty() && st.hasAoeSkill()) {
            st.aoeBreaks += brokenPositions.size();
            if (st.aoeBreaks >= 25) {
                st.aoeBreaks = 0;
                class_243 look = player.method_5720();
                for (int step = 1; step <= 6; step++) {
                    class_2338 bp = new class_2338(
                            (int) Math.floor(center.method_10263() + 0.5 + look.field_1352 * step),
                            (int) Math.floor(center.method_10264() + 0.5 + look.field_1351 * step),
                            (int) Math.floor(center.method_10260() + 0.5 + look.field_1350 * step)
                    );
                    if (bp.method_10264() <= -64) continue; // Final Y=-64 void-seal bedrock must be punched directly!
                    class_2680 bs = world.method_8320(bp);
                    if (!bs.method_26215() && bs.method_26227().method_15769()) {
                        blockHpMap.remove(bp.method_10063());
                        blockHpTouchMs.remove(bp.method_10063());
                        world.method_8651(bp, cfg.keepBlockDrops, player);
                        st.blocksBroken++;
                        brokenPositions.add(bp);
                        totalCoinValue += Math.max(1.0, Math.round(IncPlayerState.computeBlockBaseGold(bs) * st.getGoldMult() * cfg.paceMultiplier * goldRushMult));
                    }
                }
                sendS2CFx(player, "skill|drill");
            }
        }

        // Spawn physical spinning Gold Coins on the ground (player must pick up / magnet-suck them!)
        if (!brokenPositions.isEmpty() && totalCoinValue > 0.0) {
            spawnPhysicalGoldCoins(world, brokenPositions, totalCoinValue);
        }

        if (stateChanged) {
            sendS2CSync(player, st);
        }
    }

    private static double computeBlockHpAt(class_2680 bs, int y, IncConfig cfg) {
        double base = IncPlayerState.computeBlockMaxHp(bs, cfg);
        // Ultimate final bedrock layer (Y = -64): ~30 seconds at full max build (2750x -> ~84.5B HP) -> breaks into Void!
        if (y <= -64) {
            return base * 2750.0;
        }
        return base;
    }

    private void spawnPhysicalGoldCoins(class_3218 world, List<class_2338> positions, double totalValue) {
        if (IncBridge.GOLD_COIN_ITEM == null) return;
        // Cap physical coins spawned per punch to 8 so even 13x13 AoE stays buttery smooth!
        int count = Math.min(8, positions.size());
        double valPerCoin = totalValue / count;
        long nowMs = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            class_2338 p = positions.get((i * positions.size()) / count);
            class_1799 coinStack = new class_1799(IncBridge.GOLD_COIN_ITEM, 1);
            class_2487 nbt = coinStack.method_7948();
            nbt.method_10549("cninc_gold", valPerCoin);
            nbt.method_10544("cninc_spawn_ms", nowMs);
            nbt.method_10549("cninc_ox", p.method_10263() + 0.5);
            nbt.method_10549("cninc_oy", p.method_10264() + 0.85);
            nbt.method_10549("cninc_oz", p.method_10260() + 0.5);

            double vx = (Math.random() - 0.5) * 0.28;
            double vy = 0.28 + Math.random() * 0.14;
            double vz = (Math.random() - 0.5) * 0.28;
            class_1542 coinEntity = new class_1542(
                    world,
                    p.method_10263() + 0.5,
                    p.method_10264() + 0.5,
                    p.method_10260() + 0.5,
                    coinStack, vx, vy, vz
            );
            // Prevent vanilla inventory pickup so coins ONLY get absorbed by our Magnet/Coin Collector!
            coinEntity.method_6982(32767);
            world.method_8649(coinEntity);
        }
    }

    private void handleServerBuy(class_3222 player, IncPlayerState st, String payload) {
        int id;
        try {
            id = Integer.parseInt(payload.trim());
        } catch (Throwable t) {
            return;
        }
        if (id < 0 || id >= IncPlayerState.UPGRADE_COUNT || st.isMaxLevel(id)) return;
        double cost = st.getUpgradeCost(id);
        if (st.gold + 1e-6 < cost) return;

        st.ensureLevelsSize();
        st.gold = Math.max(0.0, st.gold - cost);
        st.levels[id] = st.getLevel(id) + 1;
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|" + id);
    }

    private void handleShopBuySlot(class_3222 player, IncPlayerState st, String payload) {
        if (!st.isShopUnlocked() && !IncConfig.get().devMode) return;
        int slot;
        try { slot = Integer.parseInt(payload.trim()); } catch (Throwable t) { return; }
        if (slot < 0 || slot >= IncPlayerState.SHOP_SLOTS) return;
        if ((st.shopBoughtMask & (1 << slot)) != 0) return;
        st.ensureLevelsSize();
        int trinketId = st.shopStock[slot];
        if (trinketId < 0 || trinketId >= IncBridge.TRINKET_COUNT) return;
        double cost = IncPlayerState.TRINKET_COSTS[trinketId];
        if (st.gold + 1e-6 < cost) return;

        st.gold = Math.max(0.0, st.gold - cost);
        st.shopBoughtMask |= (1 << slot);
        giveTrinketToPlayer(player, trinketId);
        syncGearFromInventory(player, st);
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|shop");
    }

    private void handleDevShopSlot(class_3222 player, IncPlayerState st, String payload) {
        if (!IncConfig.get().devMode) return;
        int slot;
        try { slot = Integer.parseInt(payload.trim()); } catch (Throwable t) { return; }
        if (slot < 0 || slot >= IncPlayerState.SHOP_SLOTS) return;
        st.ensureLevelsSize();
        int trinketId = st.shopStock[slot];
        if (trinketId < 0 || trinketId >= IncBridge.TRINKET_COUNT) return;
        giveTrinketToPlayer(player, trinketId);
        syncGearFromInventory(player, st);
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|dev");
    }

    private void handleShopManualRefresh(class_3222 player, IncPlayerState st) {
        if (!st.isShopUnlocked() && !IncConfig.get().devMode) return;
        double cost = st.getManualRefreshCost();
        if (!IncConfig.get().devMode) {
            if (st.gold + 1e-6 < cost) return;
            st.gold = Math.max(0.0, st.gold - cost);
            st.shopManualRefreshes++;
        }
        st.rollFreshShop(System.currentTimeMillis());
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|refresh");
    }

    private static void giveTrinketToPlayer(class_3222 player, int trinketId) {
        class_1792 item = IncBridge.ALL_TRINKETS[trinketId];
        if (item == null) return;
        class_1799 stack = new class_1799(item, 1);
        // Prefer placing straight into an empty active Trinket Hotbar slot (0..4)!
        for (int s = 0; s < 5; s++) {
            if (player.method_31548().method_5438(s).method_7960()) {
                player.method_31548().method_5447(s, stack);
                return;
            }
        }
        // Otherwise place into 27-slot storage backpack (9..35)!
        for (int s = 9; s < 36; s++) {
            if (player.method_31548().method_5438(s).method_7960()) {
                player.method_31548().method_5447(s, stack);
                return;
            }
        }
        player.method_7328(stack, false);
    }

    private void handleGolemBuy(class_3222 player, IncPlayerState st, String payload) {
        if (!st.isShopUnlocked() && !IncConfig.get().devMode) return;
        int id;
        try {
            id = Integer.parseInt(payload.trim());
        } catch (Throwable t) {
            return;
        }
        switch (id) {
            case 0 -> {
                if (st.golemCount >= st.getEffectiveGolemCap()) return;
                double cost = st.getGolemCountCost();
                if (st.gold + 1e-6 < cost) return;
                st.gold = Math.max(0.0, st.gold - cost);
                st.golemCount++;
            }
            case 1 -> {
                if (st.golemDmgLv >= IncPlayerState.GOLEM_MAX_DMG_LV) return;
                double cost = st.getGolemDmgCost();
                if (st.gold + 1e-6 < cost) return;
                st.gold = Math.max(0.0, st.gold - cost);
                st.golemDmgLv++;
            }
            case 2 -> {
                if (st.golemSpdLv >= IncPlayerState.GOLEM_MAX_SPD_LV) return;
                double cost = st.getGolemSpdCost();
                if (st.gold + 1e-6 < cost) return;
                st.gold = Math.max(0.0, st.gold - cost);
                st.golemSpdLv++;
            }
            default -> { return; }
        }
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|golem");
    }

    private void handleDevUpgrade(class_3222 player, IncPlayerState st, String payload) {
        if (!IncConfig.get().devMode) return;
        String[] parts = payload.split("\\|");
        if (parts.length < 2) return;
        int id, delta;
        try {
            id = Integer.parseInt(parts[0]);
            delta = Integer.parseInt(parts[1]);
        } catch (Throwable t) {
            return;
        }
        if (id < 0 || id >= IncPlayerState.UPGRADE_COUNT) return;
        st.ensureLevelsSize();
        int next = Math.max(0, Math.min(IncPlayerState.MAX_LEVELS[id], st.getLevel(id) + delta));
        st.levels[id] = next;
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|dev");
    }

    private void handleDevGolem(class_3222 player, IncPlayerState st, String payload) {
        if (!IncConfig.get().devMode) return;
        String[] parts = payload.split("\\|");
        if (parts.length < 2) return;
        int id, delta;
        try {
            id = Integer.parseInt(parts[0]);
            delta = Integer.parseInt(parts[1]);
        } catch (Throwable t) {
            return;
        }
        switch (id) {
            case 0 -> st.golemCount = Math.max(0, Math.min(st.getEffectiveGolemCap(), st.golemCount + delta));
            case 1 -> st.golemDmgLv = Math.max(0, Math.min(IncPlayerState.GOLEM_MAX_DMG_LV, st.golemDmgLv + delta));
            case 2 -> st.golemSpdLv = Math.max(0, Math.min(IncPlayerState.GOLEM_MAX_SPD_LV, st.golemSpdLv + delta));
            default -> { return; }
        }
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|dev");
    }

    private void handleDevShop(class_3222 player, IncPlayerState st, String payload) {
        if (!IncConfig.get().devMode) return;
        String[] parts = payload.split("\\|");
        if (parts.length < 2) return;
        String kind = parts[0];
        int tier;
        try {
            tier = Integer.parseInt(parts[1]);
        } catch (Throwable t) {
            return;
        }
        if (tier < 0 || tier >= 5) return;
        class_1792 item = "g".equals(kind) ? IncBridge.GAUNTLET_ITEMS[tier] : IncBridge.PICKAXE_ITEMS[tier];
        if (item == null) return;
        class_1799 stack = new class_1799(item, 1);
        if (!player.method_31548().method_7394(stack)) {
            player.method_7328(stack, false);
        }
        syncGearFromInventory(player, st);
        saveServerProgress();
        sendS2CSync(player, st);
        sendS2CFx(player, "upgrade|dev");
    }

    private void handleHostConfigSync(class_3222 player, String payload) {
        // Strictly Host / OP only (permission level >= 2) so guests always follow host settings!
        if (!player.method_5687(2)) return;
        String[] parts = payload.split("\\|");
        if (parts.length < 4) return;
        try {
            IncConfig cfg = IncConfig.get();
            cfg.paceMultiplier = Double.parseDouble(parts[0]);
            cfg.blockHpMultiplier = Double.parseDouble(parts[1]);
            cfg.keepBlockDrops = "1".equals(parts[2]);
            cfg.devMode = "1".equals(parts[3]);
            cfg.save();
        } catch (Throwable ignored) {}
    }

    private void handlePackMerchant(class_3222 player, String payload) {
        if (IncBridge.PORTABLE_MERCHANT_ITEM == null) return;
        int entityId;
        try {
            entityId = Integer.parseInt(payload.trim());
        } catch (Throwable t) {
            return;
        }
        class_3218 world = player.method_51469();
        class_1297 ent = world.method_8469(entityId);
        if (ent != null && ent.method_5805() && ent.method_5752().contains(IncBridge.MERCHANT_TAG)) {
            ent.method_31472();
            class_1799 portable = new class_1799(IncBridge.PORTABLE_MERCHANT_ITEM, 1);
            if (!player.method_31548().method_7394(portable)) {
                player.method_7328(portable, false);
            }
            sendS2CFx(player, "upgrade|pack");
        }
    }

    private void handlePlaceMerchant(class_3222 player, String payload) {
        if (IncBridge.PORTABLE_MERCHANT_ITEM == null) return;
        String[] parts = payload.split("\\|");
        if (parts.length < 2) return;
        long posLong;
        int sideId;
        try {
            posLong = Long.parseLong(parts[0]);
            sideId = Integer.parseInt(parts[1]);
        } catch (Throwable t) {
            return;
        }

        // Consume 1 portable_merchant from mainhand or offhand
        class_1799 main = player.method_6047();
        class_1799 off = player.method_6079();
        class_1799 used = (main.method_7909() == IncBridge.PORTABLE_MERCHANT_ITEM) ? main
                : ((off.method_7909() == IncBridge.PORTABLE_MERCHANT_ITEM) ? off : null);
        if (used == null || used.method_7960()) return;
        if (!player.method_7337()) {
            used.method_7934(1);
        }

        class_2338 clicked = class_2338.method_10092(posLong);
        class_2350 side = class_2350.method_10143(sideId);
        class_2338 spawnPos = clicked.method_10093(side);
        spawnIncrementalMerchant(player.method_51469(),
                spawnPos.method_10263() + 0.5,
                spawnPos.method_10264(),
                spawnPos.method_10260() + 0.5);
        sendS2CFx(player, "upgrade|place");
    }

    // -------------------------------------------------------------------------
    // Client Packet Handlers (S2C_SYNC & S2C_FX)
    // -------------------------------------------------------------------------

    @Override
    public void onClientReceiveSync(String jsonPayload) {
        try {
            IncPlayerState parsed = IncPlayerState.GSON.fromJson(jsonPayload, IncPlayerState.class);
            if (parsed != null) {
                clientState.gold = parsed.gold;
                clientState.goldPerSec = parsed.goldPerSec;
                clientState.blocksBroken = parsed.blocksBroken;
                clientState.frenzyEndMs = parsed.frenzyEndMs;
                clientState.goldRushEndMs = parsed.goldRushEndMs;
                clientState.frenzyHits = parsed.frenzyHits;
                clientState.powerHits = parsed.powerHits;
                clientState.aoeBreaks = parsed.aoeBreaks;
                clientState.critStreak = parsed.critStreak;
                clientState.gearSpeedPct = parsed.gearSpeedPct;
                clientState.gearDamagePct = parsed.gearDamagePct;
                clientState.gearChainBonus = parsed.gearChainBonus;
                clientState.gearGoldPct = parsed.gearGoldPct;
                clientState.gearCritChancePct = parsed.gearCritChancePct;
                clientState.gearCritMultBonus = parsed.gearCritMultBonus;
                clientState.gearReachBonus = parsed.gearReachBonus;
                clientState.gearMagnetBonus = parsed.gearMagnetBonus;
                clientState.gearGolemCapBonus = parsed.gearGolemCapBonus;
                clientState.gearGolemDmgPct = parsed.gearGolemDmgPct;
                clientState.shopBoughtMask = parsed.shopBoughtMask;
                clientState.shopNextRefreshMs = parsed.shopNextRefreshMs;
                clientState.shopManualRefreshes = parsed.shopManualRefreshes;
                if (parsed.shopStock != null && parsed.shopStock.length == IncPlayerState.SHOP_SLOTS) {
                    System.arraycopy(parsed.shopStock, 0, clientState.shopStock, 0, IncPlayerState.SHOP_SLOTS);
                }
                clientState.golemCount = parsed.golemCount;
                clientState.golemDmgLv = parsed.golemDmgLv;
                clientState.golemSpdLv = parsed.golemSpdLv;
                clientState.ensureLevelsSize();
                if (parsed.levels != null) {
                    int n = Math.min(parsed.levels.length, clientState.levels.length);
                    System.arraycopy(parsed.levels, 0, clientState.levels, 0, n);
                }
                if (Math.abs(clientState.gold - smoothGold) > Math.max(500.0, clientState.gold * 0.5) || clientState.gold == 0.0) {
                    smoothGold = clientState.gold;
                }
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void onClientReceiveFx(String fxPayload) {
        if (fxPayload == null || fxPayload.isEmpty()) return;
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1687 == null) return;
        String[] parts = fxPayload.split("\\|");
        if (parts.length == 0) return;

        IncConfig cfg = IncConfig.get();
        long now = System.currentTimeMillis();

        switch (parts[0]) {
            case "hit" -> {
                if (parts.length < 6) return;
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                double dmg = Double.parseDouble(parts[4]);
                boolean crit = "1".equals(parts[5]);

                class_2338 pos = new class_2338(x, y, z);
                class_2680 bs = mc.field_1687.method_8320(pos);
                worldFx.triggerJelly(pos, bs, crit ? 1.45f : 1.0f);
                if (parts.length >= 7) {
                    worldFx.updateDamageHeat(pos, Float.parseFloat(parts[6]));
                }
                worldFx.spawnDamageText(x + 0.5, y + 0.85, z + 0.5, dmg, crit);

                if (cfg.enablePitchSound && (now - lastHitSoundMs >= 65L)) {
                    lastHitSoundMs = now;
                    float pitch = crit ? 1.35f : (0.92f + (float) (Math.random() * 0.18));
                    mc.method_1483().method_4873(class_1109.method_4757(crit ? SND_CRIT : SND_SLIME_HIT, pitch, crit ? 0.22f : 0.16f));
                }
            }
            case "break" -> {
                if (parts.length < 6) return;
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                double dmg = Double.parseDouble(parts[4]);
                boolean crit = "1".equals(parts[5]);
                worldFx.triggerShatterBurst(new class_2338(x, y, z));
                worldFx.spawnDamageText(x + 0.5, y + 0.65, z + 0.5, dmg, crit);
            }
            case "coin" -> {
                if (parts.length < 5) return;
                double x = Double.parseDouble(parts[1]);
                double y = Double.parseDouble(parts[2]);
                double z = Double.parseDouble(parts[3]);
                double gold = Double.parseDouble(parts[4]);
                worldFx.spawnGoldText(x, y, z, gold);

                if (cfg.enablePitchSound && (now - lastCoinSoundMs >= 45L)) {
                    if (now - lastCoinSoundMs > 900L) pitchCombo = 0;
                    else pitchCombo = Math.min(16, pitchCombo + 1);
                    lastCoinSoundMs = now;
                    float pitch = Math.min(2.0f, 0.90f + pitchCombo * 0.07f);
                    mc.method_1483().method_4873(class_1109.method_4757(SND_XP_ORB, pitch, 0.26f));
                }
            }
            case "skill" -> {
                if (cfg.enablePitchSound) {
                    mc.method_1483().method_4873(class_1109.method_4757(SND_TOTEM, 1.45f, 0.70f));
                }
            }
            case "upgrade" -> {
                if (cfg.enablePitchSound) {
                    mc.method_1483().method_4873(class_1109.method_4757(SND_LEVELUP, 1.35f, 0.65f));
                }
            }
            case "reset" -> {
                worldFx.clearAll();
                smoothGold = 0.0;
                pitchCombo = 0;
            }
            default -> {}
        }
    }

    // -------------------------------------------------------------------------
    // UI Screens & Helpers
    // -------------------------------------------------------------------------

    @Override
    public class_437 createUpgradeScreen(class_437 parent) {
        return new IncUpgradeScreen(parent, this, 0);
    }

    @Override
    public class_437 createMerchantScreen(class_437 parent, int merchantEntityId) {
        return new IncUpgradeScreen(parent, this, 1);
    }

    @Override
    public class_437 createConfigScreen(class_437 parent) {
        return new IncConfigScreen(parent, this);
    }

    public static void sendC2SAction(String action, String payload) {
        try {
            if (ClientPlayNetworking.canSend(IncBridge.C2S_ACTION)) {
                class_2540 buf = PacketByteBufs.create();
                buf.method_10814(action);
                buf.method_10814(payload != null ? payload : "");
                ClientPlayNetworking.send(IncBridge.C2S_ACTION, buf);
            }
        } catch (Throwable ignored) {}
    }

    private static void sendS2CSync(class_3222 player, IncPlayerState st) {
        try {
            class_2540 buf = PacketByteBufs.create();
            buf.method_10814(IncPlayerState.GSON.toJson(st));
            ServerPlayNetworking.send(player, IncBridge.S2C_SYNC, buf);
        } catch (Throwable ignored) {}
    }

    private static void sendS2CFx(class_3222 player, String fx) {
        try {
            class_2540 buf = PacketByteBufs.create();
            buf.method_10814(fx);
            ServerPlayNetworking.send(player, IncBridge.S2C_FX, buf);
        } catch (Throwable ignored) {}
    }

    private IncPlayerState getOrCreateState(UUID uid) {
        return serverStates.computeIfAbsent(uid, k -> new IncPlayerState());
    }

    private void recordGoldGain(UUID uid, long nowMs, double amount) {
        Deque<GoldSample> q = goldWindows.computeIfAbsent(uid, k -> new ArrayDeque<>());
        q.addLast(new GoldSample(nowMs, amount));
        while (!q.isEmpty() && nowMs - q.peekFirst().timeMs > 3000L) {
            q.removeFirst();
        }
    }

    private double computeGoldPerSec(UUID uid, long nowMs) {
        Deque<GoldSample> q = goldWindows.get(uid);
        if (q == null || q.isEmpty()) return 0.0;
        while (!q.isEmpty() && nowMs - q.peekFirst().timeMs > 3000L) {
            q.removeFirst();
        }
        if (q.isEmpty()) return 0.0;
        double sum = 0.0;
        for (GoldSample s : q) sum += s.amount;
        return sum / 3.0;
    }

    private synchronized void loadServerProgress() {
        try {
            Path f = IncConfig.getProgressFile();
            if (!Files.isRegularFile(f)) return;
            String raw = Files.readString(f, StandardCharsets.UTF_8);
            Type mapType = new TypeToken<Map<String, IncPlayerState>>() {}.getType();
            Map<String, IncPlayerState> loaded = IncPlayerState.GSON.fromJson(raw, mapType);
            if (loaded != null) {
                for (Map.Entry<String, IncPlayerState> e : loaded.entrySet()) {
                    try {
                        UUID uid = UUID.fromString(e.getKey());
                        if (e.getValue() != null) serverStates.put(uid, e.getValue());
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
    }

    private synchronized void saveServerProgress() {
        try {
            Files.createDirectories(IncConfig.getConfigDir());
            Map<String, IncPlayerState> out = new HashMap<>();
            for (Map.Entry<UUID, IncPlayerState> e : serverStates.entrySet()) {
                out.put(e.getKey().toString(), e.getValue());
            }
            Files.writeString(IncConfig.getProgressFile(), IncPlayerState.GSON.toJson(out), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }
}
