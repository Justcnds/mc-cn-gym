package com.cngym.shell;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

public final class GymHubCompat {
    private static final boolean HUB_LOADED = FabricLoader.getInstance().isModLoaded("cnhub");
    private static volatile boolean standaloneEnabled = true;

    private GymHubCompat() {}

    public static boolean isHubLoaded() { return HUB_LOADED; }

    public static boolean isEnabled(String modId) {
        return HUB_LOADED ? GymHubRealBridge.isEnabled(modId) : standaloneEnabled;
    }

    public static void setEnabled(String modId, boolean enabled, MinecraftServer server, boolean broadcast) {
        standaloneEnabled = enabled;
        if (HUB_LOADED) {
            GymHubRealBridge.setEnabled(modId, enabled, server, broadcast);
        } else if (!enabled && server != null) {
            GymHotEngine e = GymBridge.getEngine();
            if (e != null) e.forceCleanupOnDisable(server);
        }
    }

    public static void registerMain() {
        if (HUB_LOADED) GymHubRealBridge.registerMain();
    }

    public static void registerClient() {
        if (HUB_LOADED) GymHubRealBridge.registerClient();
    }
}
