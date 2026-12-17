package com.cninc.shell;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

public final class IncHubCompat {
    private static final boolean HUB_LOADED = FabricLoader.getInstance().isModLoaded("cnhub");
    private static volatile boolean standaloneEnabled = true;

    private IncHubCompat() {}

    public static boolean isHubLoaded() { return HUB_LOADED; }

    public static boolean isEnabled(String modId) {
        return HUB_LOADED ? IncHubRealBridge.isEnabled(modId) : standaloneEnabled;
    }

    public static void setEnabled(String modId, boolean enabled, MinecraftServer server, boolean broadcast) {
        standaloneEnabled = enabled;
        if (HUB_LOADED) {
            IncHubRealBridge.setEnabled(modId, enabled, server, broadcast);
        } else if (!enabled && server != null) {
            IncHotEngine e = IncBridge.getEngine();
            if (e != null) e.forceCleanupOnDisable(server);
        }
    }

    public static void registerMain() {
        if (HUB_LOADED) {
            IncHubRealBridge.registerMain();
        }
    }

    public static void registerClient() {
        if (HUB_LOADED) {
            IncHubRealBridge.registerClient();
        }
    }
}
