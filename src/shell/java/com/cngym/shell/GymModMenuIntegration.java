package com.cngym.shell;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class GymModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            GymHotEngine e = GymBridge.getEngine();
            return (e != null) ? e.createConfigScreen(parent) : parent;
        };
    }
}
