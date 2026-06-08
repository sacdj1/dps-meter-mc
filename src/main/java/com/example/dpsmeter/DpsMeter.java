package com.example.dpsmeter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DpsMeter implements ClientModInitializer {

    public static final String MOD_ID = "dps_meter";
    public static DpsConfig config;
    public static DpsTracker tracker;

    public record HitRecord(double x, double y, double z, long timeMs) {
        public boolean isNear(double ex, double ey, double ez, long now) {
            if (now - timeMs > 800L) return false;
            double dx = ex - x, dz = ez - z, dy = ey - y;
            return dx * dx + dz * dz < 36.0 && Math.abs(dy) < 5.0;
        }
    }

    public static final List<HitRecord> recentHits = new ArrayList<>();
    // Tracks player-owned projectiles in flight: entity ID → last known [x, y, z]
    private static final Map<Integer, double[]> trackedProjectiles = new HashMap<>();
    private static boolean wasTogglePressed = false;
    private static boolean wasVlPressed = false;

    @Override
    public void onInitializeClient() {
        config = DpsConfig.load();
        tracker = new DpsTracker();

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            recentHits.add(new HitRecord(entity.getX(), entity.getY(), entity.getZ(), System.currentTimeMillis()));
            return InteractionResult.PASS;
        });

        HudRenderCallback.EVENT.register(DpsHudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tracker.tick();
            long now = System.currentTimeMillis();
            recentHits.removeIf(h -> now - h.timeMs() > 2000L);

            // Projectile hit tracking for On Hit mode
            if (config.dpsMode == DpsConfig.DpsMode.ON_HIT
                    && client.level != null && client.player != null) {
                Set<Integer> liveIds = new HashSet<>();
                for (Entity e : client.level.entitiesForRendering()) {
                    if (!(e instanceof Projectile proj)) continue;
                    if (!client.player.equals(proj.getOwner())) continue;
                    int id = proj.getId();
                    liveIds.add(id);
                    trackedProjectiles.put(id, new double[]{proj.getX(), proj.getY(), proj.getZ()});
                }
                // Projectiles no longer in the world → they hit something
                List<Integer> gone = new ArrayList<>();
                for (Integer id : trackedProjectiles.keySet()) {
                    if (!liveIds.contains(id)) gone.add(id);
                }
                for (Integer id : gone) {
                    double[] pos = trackedProjectiles.remove(id);
                    recentHits.add(new HitRecord(pos[0], pos[1], pos[2], System.currentTimeMillis()));
                }
            } else if (config.dpsMode != DpsConfig.DpsMode.ON_HIT) {
                trackedProjectiles.clear();
            }

            // Key toggles
            if (client.player != null && client.screen == null) {
                Window window = Minecraft.getInstance().getWindow();

                // V — cycle Team/Solo/On Hit
                boolean pressed = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_V);
                if (pressed && !wasTogglePressed) {
                    DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                    config.dpsMode = modes[(config.dpsMode.ordinal() + 1) % modes.length];
                    config.save();
                    String modeName = switch (config.dpsMode) {
                        case TEAM   -> "§aTeam";
                        case SOLO   -> "§eSolo";
                        case ON_HIT -> "§bOn Hit";
                    };
                    client.player.displayClientMessage(Component.literal("DPS Mode: " + modeName), true);
                }
                wasTogglePressed = pressed;

                // N — toggle VL mode on/off
                boolean vlPressed = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_N);
                if (vlPressed && !wasVlPressed) {
                    config.vlMode = !config.vlMode;
                    config.save();
                    String vlLabel = config.vlMode ? "§dVL Mode: ON" : "§7VL Mode: OFF";
                    client.player.displayClientMessage(Component.literal(vlLabel), true);
                }
                wasVlPressed = vlPressed;
            } else {
                wasTogglePressed = false;
                wasVlPressed = false;
            }
        });
    }
}
