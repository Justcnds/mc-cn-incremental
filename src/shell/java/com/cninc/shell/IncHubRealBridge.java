package com.cninc.shell;

import com.cnhub.api.CnHubApi;
import net.minecraft.class_310;
import net.minecraft.server.MinecraftServer;
import org.lwjgl.glfw.GLFW;

public final class IncHubRealBridge {
    private IncHubRealBridge() {}

    public static boolean isEnabled(String modId) {
        return CnHubApi.isEnabled(modId);
    }

    public static void setEnabled(String modId, boolean enabled, MinecraftServer server, boolean broadcast) {
        CnHubApi.setEnabled(modId, enabled, server, broadcast);
    }

    public static void registerMain() {
        CnHubApi.registerMod(new CnHubApi.ModDescriptor(
                IncBridge.MOD_ID,
                IncBridge.DISPLAY_NAME,
                "双手欧拉果冻挖掘增量世界",
                CnHubApi.ModCategory.GAMEPLAY,
                80,
                true,
                (enabled, server) -> {
                    if (!enabled && IncBridge.getEngine() != null) {
                        IncBridge.getEngine().forceCleanupOnDisable(server);
                    }
                }
        ));
    }

    public static void registerClient() {
        CnHubApi.bindClientKey(IncBridge.MOD_ID, "打开增量升级面板", GLFW.GLFW_KEY_U, () -> IncBridge.KEY_UPGRADE);
        CnHubApi.setClientMenuOpener(IncBridge.MOD_ID, () -> {
            class_310 mc = class_310.method_1551();
            IncHotEngine e = IncBridge.getEngine();
            if (mc != null && e != null) {
                mc.method_1507(e.createConfigScreen(mc.field_1755));
            }
        });
    }
}
