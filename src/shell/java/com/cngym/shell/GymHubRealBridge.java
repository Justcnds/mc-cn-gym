package com.cngym.shell;

import com.cnhub.api.CnHubApi;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.server.MinecraftServer;

import java.util.Collections;
import java.util.List;

public final class GymHubRealBridge {
    private GymHubRealBridge() {}

    public static boolean isEnabled(String modId) {
        return CnHubApi.isEnabled(modId);
    }

    public static void setEnabled(String modId, boolean enabled, MinecraftServer server, boolean broadcast) {
        CnHubApi.setEnabled(modId, enabled, server, broadcast);
    }

    public static void registerMain() {
        CnHubApi.registerMod(new CnHubApi.ModDescriptor(
                GymBridge.MOD_ID,
                GymBridge.DISPLAY_NAME,
                "Blender精模哑铃 + 第二人称举铁 + 4阶一拳超人",
                CnHubApi.ModCategory.GAMEPLAY,
                75,
                true,
                (enabled, server) -> {
                    if (!enabled) {
                        GymHotEngine e = GymBridge.getEngine();
                        if (e != null) e.forceCleanupOnDisable(server);
                    }
                }
        ));
        CnHubApi.registerCreativeItems(
                GymBridge.MOD_ID,
                GymBridge.DISPLAY_NAME,
                75,
                () -> GymBridge.DUMBBELL_ITEM != null
                        ? List.of(new class_1799(GymBridge.DUMBBELL_ITEM))
                        : Collections.emptyList()
        );
    }

    public static void registerClient() {
        CnHubApi.setClientMenuOpener(GymBridge.MOD_ID, () -> {
            GymHotEngine e = GymBridge.getEngine();
            class_310 mc = class_310.method_1551();
            if (mc != null && e != null) {
                mc.method_1507(e.createConfigScreen(mc.field_1755));
            }
        });
    }
}
