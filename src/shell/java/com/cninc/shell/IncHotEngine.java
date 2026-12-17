package com.cninc.shell;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_3222;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_746;
import net.minecraft.server.MinecraftServer;

public interface IncHotEngine {
    void onHotLoaded(String reason);
    void onHotUnloading();
    void onServerTick(MinecraftServer server);
    void onClientTick();
    void forceCleanupOnDisable(MinecraftServer server);

    // Client attack-block interception (single click & hold-to-auto-ora!)
    boolean onClientAttackBlock(class_2338 pos, class_2350 side);
    boolean onClientContinueBreaking(class_2338 pos, class_2350 side);

    // First-person dual-hand alternating punch renderer
    boolean renderDualHandsFirstPerson(float tickDelta, class_4587 matrices, class_4597.class_4598 consumers,
                                       class_746 player, int light);

    // 3D world jelly-bounce blocks + 3D floating damage/crit/gold numbers
    void renderWorldFx(WorldRenderContext ctx);

    // Minimalist 3:4 centered top HUD
    void renderHudOverlay(class_332 ctx, float tickDelta);

    // Networking
    void onServerReceiveAction(class_3222 player, String action, String payload);
    void onClientReceiveSync(String jsonPayload);
    void onClientReceiveFx(String fxPayload);

    // UI screens
    class_437 createUpgradeScreen(class_437 parent);
    class_437 createMerchantScreen(class_437 parent, int merchantEntityId);
    class_437 createConfigScreen(class_437 parent);
}
