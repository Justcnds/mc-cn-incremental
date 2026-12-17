package com.cninc.shell;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1269;
import net.minecraft.class_1792;
import net.minecraft.class_2170;
import net.minecraft.class_2248;
import net.minecraft.class_2378;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_3222;
import net.minecraft.class_3675;
import net.minecraft.class_7923;
import net.minecraft.server.MinecraftServer;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Static Fabric Shell for Incremental World ("增量世界").
 */
public class IncShellMod implements ModInitializer, ClientModInitializer {
    private static boolean mainInit = false;
    private static boolean clientInit = false;
    private static int autoWatchTicks = 0;
    private static long lastKnownHotMtime = 0L;
    private static ChildFirstHotLoader currentLoader = null;

    @Override
    public void onInitialize() {
        if (mainInit) return;
        mainInit = true;

        IncHubCompat.registerMain();

        // Register custom "增量世界" ChunkGenerator for World Creation preset
        try {
            class_2378.method_10230(class_7923.field_41157, new class_2960(IncBridge.MOD_ID, "incremental"), IncChunkGenerator.CODEC);
        } catch (Throwable t) {
            System.err.println("[CnInc] Failed registering incremental chunk generator: " + t.getMessage());
        }

        // Register custom physical Gold Coin, Portable Merchant, and all 25 Trinkets!
        try {
            IncBridge.GOLD_COIN_ITEM = registerItem("gold_coin", 64);
            IncBridge.PORTABLE_MERCHANT_ITEM = registerItem("portable_merchant", 1);
            for (int i = 0; i < IncBridge.TRINKET_COUNT; i++) {
                class_1792 it = registerItem(IncBridge.TRINKET_IDS[i], 1);
                IncBridge.ALL_TRINKETS[i] = it;
                if (i < 5) IncBridge.GAUNTLET_ITEMS[i] = it;
                else if (i < 10) IncBridge.PICKAXE_ITEMS[i - 5] = it;
            }
        } catch (Throwable t) {
            System.err.println("[CnInc] Failed registering custom items: " + t.getMessage());
        }

        // Right-clicking Incremental Merchant NPC opens the custom Pixel-Art Shop UI!
        // Note: CommandTags (method_5752) are server-only, so client also checks synced CustomName (method_5797)!
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return class_1269.field_5811;
            if (player == null || world == null || entity == null) return class_1269.field_5811;
            boolean isMerchant = entity.method_5752().contains(IncBridge.MERCHANT_TAG)
                    || (entity.method_5797() != null && entity.method_5797().getString().contains("增量商贩"));
            if (isMerchant) {
                if (world.field_9236) {
                    IncHotEngine e = IncBridge.getEngine();
                    if (e != null) {
                        class_310 mc = class_310.method_1551();
                        if (mc != null && mc.field_1755 == null) {
                            mc.method_1507(e.createMerchantScreen(null, entity.method_5628()));
                        }
                    }
                }
                return class_1269.field_5812; // SUCCESS -> cancel vanilla villager trade GUI
            }
            return class_1269.field_5811;
        });

        // Right-clicking a block:
        // 1. Holding Portable Merchant -> places the Incremental Merchant NPC down in the world!
        // 2. Clicking Crafting Table -> opens Upgrade Panel instead of vanilla crafting GUI!
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return class_1269.field_5811;
            if (player == null || world == null || hitResult == null) return class_1269.field_5811;

            if (IncBridge.PORTABLE_MERCHANT_ITEM != null
                    && player.method_5998(hand).method_7909() == IncBridge.PORTABLE_MERCHANT_ITEM) {
                if (!world.field_9236 && player instanceof class_3222 sp) {
                    IncHotEngine e = IncBridge.getEngine();
                    if (e != null) {
                        e.onServerReceiveAction(sp, "place_merchant",
                                hitResult.method_17777().method_10063() + "|" + hitResult.method_17780().method_10146());
                    }
                }
                return class_1269.field_5812;
            }

            if (player.method_5715()) return class_1269.field_5811; // Sneak + right-click still allows vanilla crafting
            class_2248 craftTable = class_7923.field_41175.method_10223(new class_2960("minecraft", "crafting_table"));
            if (world.method_8320(hitResult.method_17777()).method_26204() == craftTable) {
                if (world.field_9236) {
                    IncHotEngine e = IncBridge.getEngine();
                    if (e != null) {
                        class_310 mc = class_310.method_1551();
                        if (mc != null && mc.field_1755 == null) {
                            mc.method_1507(e.createUpgradeScreen(null));
                        }
                    }
                }
                return class_1269.field_5812; // SUCCESS -> cancels vanilla CraftingScreen
            }
            return class_1269.field_5811; // PASS
        });

        // Only internal hot-reload command (per cn-fabric-mod-standard); all gameplay controls live in UI!
        CommandRegistrationCallback.EVENT.register((dispatcher, reg, env) -> {
            dispatcher.register(class_2170.method_9247("inc")
                    .then(class_2170.method_9247("reload").executes(ctx -> {
                        boolean ok = reloadHotEngine("cmd:/inc reload");
                        MinecraftServer srv = ctx.getSource().method_9211();
                        if (srv != null) {
                            for (class_3222 p : srv.method_3760().method_14571()) {
                                class_2540 buf = PacketByteBufs.create();
                                buf.method_10814("cmd:/inc reload");
                                ServerPlayNetworking.send(p, IncBridge.S2C_HOT_RELOAD, buf);
                            }
                        }
                        ctx.getSource().method_9226(() -> class_2561.method_43470(
                                ok ? "§a[增量世界] 热重载成功！" : "§c[增量世界] 热重载失败"), false);
                        return ok ? 1 : 0;
                    })));
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            server.execute(() -> {
                IncHotEngine e = IncBridge.getEngine();
                if (e != null && handler.field_14140 != null) {
                    e.onServerReceiveAction(handler.field_14140, "req_sync", "");
                }
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            checkAutoHotReload(server);
            if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
            IncHotEngine e = IncBridge.getEngine();
            if (e != null) e.onServerTick(server);
        });

        ServerPlayNetworking.registerGlobalReceiver(IncBridge.C2S_ACTION, (server, player, handler, buf, sender) -> {
            String action = buf.method_19772();
            String payload = buf.method_19772();
            server.execute(() -> {
                if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
                IncHotEngine e = IncBridge.getEngine();
                if (e != null) e.onServerReceiveAction(player, action, payload);
            });
        });

        ensureHotEngineLoaded("shell-main-init");
    }

    private static class_1792 registerItem(String name, int maxCount) {
        return class_2378.method_10230(
                class_7923.field_41178,
                new class_2960(IncBridge.MOD_ID, name),
                new class_1792(new class_1792.class_1793().method_7889(maxCount))
        );
    }

    @Override
    public void onInitializeClient() {
        if (clientInit) return;
        clientInit = true;

        IncBridge.KEY_UPGRADE = KeyBindingHelper.registerKeyBinding(new class_304(
                "key.cninc.upgrade",
                class_3675.class_307.field_1668,
                GLFW.GLFW_KEY_U,
                "category.cninc"
        ));

        IncHubCompat.registerClient();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
            IncHotEngine e = IncBridge.getEngine();
            if (e != null) e.onClientTick();
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
            IncHotEngine e = IncBridge.getEngine();
            if (e != null) e.renderWorldFx(ctx);
        });

        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
            IncHotEngine e = IncBridge.getEngine();
            if (e != null) e.renderHudOverlay(drawContext, tickDelta);
        });

        ClientPlayNetworking.registerGlobalReceiver(IncBridge.S2C_SYNC, (client, handler, buf, sender) -> {
            String json = buf.method_19772();
            client.execute(() -> {
                IncHotEngine e = IncBridge.getEngine();
                if (e != null) e.onClientReceiveSync(json);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(IncBridge.S2C_FX, (client, handler, buf, sender) -> {
            String fx = buf.method_19772();
            client.execute(() -> {
                IncHotEngine e = IncBridge.getEngine();
                if (e != null) e.onClientReceiveFx(fx);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(IncBridge.S2C_HOT_RELOAD, (client, handler, buf, sender) -> {
            String reason = buf.method_19772();
            client.execute(() -> reloadHotEngine("s2c:" + reason));
        });

        ensureHotEngineLoaded("shell-client-init");
    }

    private void checkAutoHotReload(MinecraftServer server) {
        if (++autoWatchTicks < 20) return;
        autoWatchTicks = 0;
        try {
            Path p = resolveHotJarPath();
            if (p != null && Files.isRegularFile(p)) {
                long mtime = Files.getLastModifiedTime(p).toMillis();
                if (lastKnownHotMtime > 0L && mtime > lastKnownHotMtime) {
                    if (reloadHotEngine("auto-watch")) {
                        for (class_3222 pl : server.method_3760().method_14571()) {
                            class_2540 buf = PacketByteBufs.create();
                            buf.method_10814("auto-watch");
                            ServerPlayNetworking.send(pl, IncBridge.S2C_HOT_RELOAD, buf);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static Path resolveHotJarPath() {
        Path dev = Path.of("E:\\cursorProject\\mc-cn-incremental\\build\\libs\\mc-cn-incremental-hot.jar");
        if (Files.isRegularFile(dev)) return dev;
        Path cfgDir = FabricLoader.getInstance().getConfigDir().resolve("cninc");
        Path staged = cfgDir.resolve("hot.jar");
        try {
            if (!Files.isRegularFile(staged)) {
                Files.createDirectories(cfgDir);
                try (InputStream in = IncShellMod.class.getResourceAsStream("/hot-bundle/mc-cn-incremental-hot.jar")) {
                    if (in != null) Files.copy(in, staged, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (Throwable ignored) {}
        return Files.isRegularFile(staged) ? staged : null;
    }

    private static synchronized void ensureHotEngineLoaded(String reason) {
        if (IncBridge.getEngine() == null) reloadHotEngine(reason);
    }

    public static synchronized boolean reloadHotEngine(String reason) {
        try {
            Path src = resolveHotJarPath();
            if (src == null || !Files.isRegularFile(src)) return false;
            lastKnownHotMtime = Files.getLastModifiedTime(src).toMillis();

            Path tmpDir = FabricLoader.getInstance().getConfigDir().resolve("cninc").resolve("hot_tmp");
            Files.createDirectories(tmpDir);
            Path copy = tmpDir.resolve("hot-" + System.currentTimeMillis() + ".jar");
            Files.copy(src, copy, StandardCopyOption.REPLACE_EXISTING);

            ChildFirstHotLoader nextLoader = new ChildFirstHotLoader(new URL[]{copy.toUri().toURL()}, IncShellMod.class.getClassLoader());
            Class<?> cls = nextLoader.loadClass("com.cninc.hot.IncHotEngineImpl");
            IncHotEngine next = (IncHotEngine) cls.getDeclaredConstructor().newInstance();

            IncHotEngine prev = IncBridge.getEngine();
            ChildFirstHotLoader prevLoader = currentLoader;
            if (prev != null) {
                try { prev.onHotUnloading(); } catch (Throwable ignored) {}
            }

            IncBridge.setEngine(next);
            currentLoader = nextLoader;
            next.onHotLoaded(reason);

            if (prevLoader != null) {
                Thread closer = new Thread(() -> {
                    try { Thread.sleep(2000L); prevLoader.close(); } catch (Throwable ignored) {}
                }, "CnInc-OldLoaderClose");
                closer.setDaemon(true);
                closer.start();
            }
            return true;
        } catch (Throwable t) {
            System.err.println("[CnInc] Failed loading hot engine: " + t.getMessage());
            t.printStackTrace();
            return false;
        }
    }
}
