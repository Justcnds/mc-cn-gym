package com.cngym.shell;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1269;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_2170;
import net.minecraft.class_2248;
import net.minecraft.class_2378;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_4970;
import net.minecraft.class_7923;
import net.minecraft.server.MinecraftServer;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Static Fabric Shell for One-Punch Gym ("一拳健身房").
 */
public class GymShellMod implements ModInitializer, ClientModInitializer {
    private static boolean mainInit = false;
    private static boolean clientInit = false;
    private static int autoWatchTicks = 0;
    private static long lastKnownHotMtime = 0L;
    private static ChildFirstHotLoader currentLoader = null;

    @Override
    public void onInitialize() {
        if (mainInit) return;
        mainInit = true;

        // Register placeable 3D Blender Dumbbell Block & BlockItem
        try {
            class_2960 id = new class_2960(GymBridge.MOD_ID, "dumbbell");
            GymBridge.DUMBBELL_BLOCK = class_2378.method_10230(
                    class_7923.field_41175,
                    id,
                    new class_2248(class_4970.class_2251.method_9637().method_9629(1.2f, 6.0f).method_22488())
            );
            GymBridge.DUMBBELL_ITEM = class_2378.method_10230(
                    class_7923.field_41178,
                    id,
                    new class_1747(GymBridge.DUMBBELL_BLOCK, new class_1792.class_1793().method_7889(1))
            );
        } catch (Throwable t) {
            System.err.println("[CnGym] Failed registering dumbbell block/item: " + t.getMessage());
        }

        GymHubCompat.registerMain();

        // Right-clicking a placed Dumbbell on the ground enters Front-Facing Second-Person Workout Mode!
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return class_1269.field_5811;
            if (player == null || world == null || hitResult == null) return class_1269.field_5811;
            if (GymBridge.DUMBBELL_BLOCK != null
                    && world.method_8320(hitResult.method_17777()).method_26204() == GymBridge.DUMBBELL_BLOCK) {
                if (world.field_9236) {
                    GymHotEngine e = GymBridge.getEngine();
                    if (e != null) {
                        e.onClientRightClickDumbbellBlock(hitResult.method_17777());
                    }
                }
                return class_1269.field_5812; // SUCCESS
            }
            return class_1269.field_5811;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, reg, env) -> {
            dispatcher.register(class_2170.method_9247("gym")
                    .then(class_2170.method_9247("reload").executes(ctx -> {
                        boolean ok = reloadHotEngine("cmd:/gym reload");
                        MinecraftServer srv = ctx.getSource().method_9211();
                        if (srv != null) {
                            for (class_3222 p : srv.method_3760().method_14571()) {
                                class_2540 buf = PacketByteBufs.create();
                                buf.method_10814("cmd:/gym reload");
                                ServerPlayNetworking.send(p, GymBridge.S2C_HOT_RELOAD, buf);
                            }
                        }
                        ctx.getSource().method_9226(() -> class_2561.method_43470(
                                ok ? "§a[一拳健身房] 热重载成功！" : "§c[一拳健身房] 热重载失败"), false);
                        return ok ? 1 : 0;
                    })));
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            server.execute(() -> {
                GymHotEngine e = GymBridge.getEngine();
                if (e != null && handler.field_14140 != null) {
                    e.onServerReceiveAction(handler.field_14140, "req_sync", "");
                }
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            checkAutoHotReload(server);
            if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
            GymHotEngine e = GymBridge.getEngine();
            if (e != null) e.onServerTick(server);
        });

        ServerPlayNetworking.registerGlobalReceiver(GymBridge.C2S_ACTION, (server, player, handler, buf, sender) -> {
            String action = buf.method_19772();
            String payload = buf.method_19772();
            server.execute(() -> {
                if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
                GymHotEngine e = GymBridge.getEngine();
                if (e != null) e.onServerReceiveAction(player, action, payload);
            });
        });

        ensureHotEngineLoaded("shell-main-init");
    }

    @Override
    public void onInitializeClient() {
        if (clientInit) return;
        clientInit = true;

        GymHubCompat.registerClient();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
            GymHotEngine e = GymBridge.getEngine();
            if (e != null) e.onClientTick();
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
            GymHotEngine e = GymBridge.getEngine();
            if (e != null) e.renderWorldFx(ctx);
        });

        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
            GymHotEngine e = GymBridge.getEngine();
            if (e != null) e.renderHudOverlay(drawContext, tickDelta);
        });

        ClientPlayNetworking.registerGlobalReceiver(GymBridge.S2C_SYNC, (client, handler, buf, sender) -> {
            String json = buf.method_19772();
            client.execute(() -> {
                GymHotEngine e = GymBridge.getEngine();
                if (e != null) e.onClientReceiveSync(json);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(GymBridge.S2C_FX, (client, handler, buf, sender) -> {
            String fx = buf.method_19772();
            client.execute(() -> {
                GymHotEngine e = GymBridge.getEngine();
                if (e != null) e.onClientReceiveFx(fx);
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(GymBridge.S2C_HOT_RELOAD, (client, handler, buf, sender) -> {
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
                            ServerPlayNetworking.send(pl, GymBridge.S2C_HOT_RELOAD, buf);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static Path resolveHotJarPath() {
        Path dev = Path.of("E:\\cursorProject\\mc-cn-gym\\build\\libs\\mc-cn-gym-hot.jar");
        if (Files.isRegularFile(dev)) return dev;
        Path cfgDir = FabricLoader.getInstance().getConfigDir().resolve("cngym");
        Path staged = cfgDir.resolve("hot.jar");
        try {
            if (!Files.isRegularFile(staged)) {
                Files.createDirectories(cfgDir);
                try (InputStream in = GymShellMod.class.getResourceAsStream("/hot-bundle/mc-cn-gym-hot.jar")) {
                    if (in != null) Files.copy(in, staged, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (Throwable ignored) {}
        return Files.isRegularFile(staged) ? staged : null;
    }

    private static synchronized void ensureHotEngineLoaded(String reason) {
        if (GymBridge.getEngine() == null) reloadHotEngine(reason);
    }

    public static synchronized boolean reloadHotEngine(String reason) {
        try {
            Path src = resolveHotJarPath();
            if (src == null || !Files.isRegularFile(src)) return false;
            lastKnownHotMtime = Files.getLastModifiedTime(src).toMillis();

            Path tmpDir = FabricLoader.getInstance().getConfigDir().resolve("cngym").resolve("hot_tmp");
            Files.createDirectories(tmpDir);
            Path copy = tmpDir.resolve("hot-" + System.currentTimeMillis() + ".jar");
            Files.copy(src, copy, StandardCopyOption.REPLACE_EXISTING);

            ChildFirstHotLoader nextLoader = new ChildFirstHotLoader(new URL[]{copy.toUri().toURL()}, GymShellMod.class.getClassLoader());
            Class<?> cls = nextLoader.loadClass("com.cngym.hot.GymHotEngineImpl");
            GymHotEngine next = (GymHotEngine) cls.getDeclaredConstructor().newInstance();

            GymHotEngine prev = GymBridge.getEngine();
            ChildFirstHotLoader prevLoader = currentLoader;
            if (prev != null) {
                try { prev.onHotUnloading(); } catch (Throwable ignored) {}
            }

            GymBridge.setEngine(next);
            currentLoader = nextLoader;
            next.onHotLoaded(reason);

            if (prevLoader != null) {
                Thread closer = new Thread(() -> {
                    try { Thread.sleep(2000L); prevLoader.close(); } catch (Throwable ignored) {}
                }, "CnGym-OldLoaderClose");
                closer.setDaemon(true);
                closer.start();
            }
            return true;
        } catch (Throwable t) {
            System.err.println("[CnGym] Failed loading hot engine: " + t.getMessage());
            t.printStackTrace();
            return false;
        }
    }
}
