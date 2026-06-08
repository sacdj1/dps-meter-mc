package com.example.dpsmeter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.entity.event.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private static final Map<Integer, double[]> trackedProjectiles = new HashMap<>();
    private static boolean wasTogglePressed = false;
    private static boolean wasVlPressed = false;

    @Override
    public void onInitializeClient() {
        config = DpsConfig.load();
        tracker = new DpsTracker();

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            recentHits.add(new HitRecord(entity.getX(), entity.getY(), entity.getZ(), System.currentTimeMillis()));
            return ActionResult.PASS;
        });

        // Track projectile lifetime for ON_HIT mode
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof ProjectileEntity proj)) return;
            if (config.dpsMode != DpsConfig.DpsMode.ON_HIT) return;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || !client.player.equals(proj.getOwner())) return;
            trackedProjectiles.put(proj.getId(), new double[]{proj.getX(), proj.getY(), proj.getZ()});
        });

        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (!(entity instanceof ProjectileEntity proj)) return;
            double[] pos = trackedProjectiles.remove(proj.getId());
            if (pos == null) return;
            if (config.dpsMode != DpsConfig.DpsMode.ON_HIT) return;
            recentHits.add(new HitRecord(pos[0], pos[1], pos[2], System.currentTimeMillis()));
        });

        HudRenderCallback.EVENT.register(DpsHudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            tracker.tick();
            long now = System.currentTimeMillis();
            recentHits.removeIf(h -> now - h.timeMs() > 2000L);

            if (client.player != null && client.currentScreen == null) {
                long handle = MinecraftClient.getInstance().getWindow().getHandle();

                boolean pressed = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_V);
                if (pressed && !wasTogglePressed) {
                    DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                    config.dpsMode = modes[(config.dpsMode.ordinal() + 1) % modes.length];
                    config.save();
                    String modeName = switch (config.dpsMode) {
                        case TEAM   -> "§aTeam";
                        case SOLO   -> "§eSolo";
                        case ON_HIT -> "§bOn Hit";
                    };
                    client.player.sendMessage(Text.literal("DPS Mode: " + modeName), true);
                }
                wasTogglePressed = pressed;

                boolean vlPressed = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_N);
                if (vlPressed && !wasVlPressed) {
                    config.vlMode = !config.vlMode;
                    config.save();
                    String vlLabel = config.vlMode ? "§dVL Mode: ON" : "§7VL Mode: OFF";
                    client.player.sendMessage(Text.literal(vlLabel), true);
                }
                wasVlPressed = vlPressed;
            } else {
                wasTogglePressed = false;
                wasVlPressed = false;
            }
        });
    }
}
