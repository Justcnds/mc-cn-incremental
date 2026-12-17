package com.cninc.shell;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class IncModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            IncHotEngine e = IncBridge.getEngine();
            return (e != null) ? e.createConfigScreen(parent) : parent;
        };
    }
}
