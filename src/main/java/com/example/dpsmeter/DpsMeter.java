package com.example.dpsmeter;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mod(value = DpsMeter.MOD_ID, dist = Dist.CLIENT)
public class DpsMeter {

    public static final String MOD_ID = "dps_meter";
    public static DpsConfig config;
    public static DpsTracker tracker;

    public static KeyMapping openMenuKey;
    public static KeyMapping modeKey;
    public static KeyMapping vlKey;

    public record HitRecord(double x, double y, double z, long timeMs) {
        public boolean isNear(double ex, double ey, double ez, long now) {
            if (now - timeMs > 800L) return false;
            double dx = ex - x, dz = ez - z, dy = ey - y;
            return dx * dx + dz * dz < 36.0 && Math.abs(dy) < 5.0;
        }
    }

    public static final List<HitRecord> recentHits = new ArrayList<>();
    private static final Map<Integer, double[]> trackedProjectiles = new HashMap<>();

    public DpsMeter(IEventBus modEventBus) {
        config = DpsConfig.load();
        tracker = new DpsTracker();

        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::onRegisterKeyMappings);

        NeoForge.EVENT_BUS.addListener(this::onRenderGui);
        NeoForge.EVENT_BUS.addListener(this::onRenderScreen);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onAttackEntity);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        ModLoadingContext.get().registerExtensionPoint(
                IConfigScreenFactory.class,
                () -> (mc, parent) -> new DpsMainMenuScreen(parent)
        );
    }

    private void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        openMenuKey = new KeyMapping(
                "key.dps_meter.open_menu",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                "key.categories.misc"
        );
        modeKey = new KeyMapping(
                "key.dps_meter.toggle_mode",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "key.categories.misc"
        );
        vlKey = new KeyMapping(
                "key.dps_meter.toggle_vl",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                "key.categories.misc"
        );
        event.register(openMenuKey);
        event.register(modeKey);
        event.register(vlKey);
    }

    private void onAttackEntity(AttackEntityEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !event.getEntity().equals(mc.player)) return;
        Entity target = event.getTarget();
        recentHits.add(new HitRecord(target.getX(), target.getY(), target.getZ(), System.currentTimeMillis()));
    }

    private void onRenderGui(RenderGuiEvent.Post event) {
        DpsHudRenderer.render(event.getGuiGraphics(), event.getPartialTick());
    }

    private void onRenderScreen(ScreenEvent.Render.Post event) {
        DpsHudRenderer.renderOverScreen(event.getGuiGraphics());
    }

    private void onClientTick(ClientTickEvent.Post event) {
        tracker.tick();
        long now = System.currentTimeMillis();
        recentHits.removeIf(h -> now - h.timeMs() > 2000L);

        Minecraft mc = Minecraft.getInstance();

        // Projectile tracking for ON_HIT mode
        if (config.dpsMode == DpsConfig.DpsMode.ON_HIT
                && mc.level != null && mc.player != null) {
            Set<Integer> liveIds = new HashSet<>();
            for (Entity e : mc.level.entitiesForRendering()) {
                if (!(e instanceof Projectile proj)) continue;
                if (!mc.player.equals(proj.getOwner())) continue;
                int id = proj.getId();
                liveIds.add(id);
                trackedProjectiles.put(id, new double[]{proj.getX(), proj.getY(), proj.getZ()});
            }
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

        if (mc.player != null && mc.screen == null) {
            while (openMenuKey.consumeClick()) {
                mc.setScreen(new DpsMainMenuScreen(null));
            }
            while (modeKey.consumeClick()) {
                DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                config.dpsMode = modes[(config.dpsMode.ordinal() + 1) % modes.length];
                config.save();
                String modeName = switch (config.dpsMode) {
                    case TEAM   -> "§aTeam";
                    case SOLO   -> "§eSolo";
                    case ON_HIT -> "§bOn Hit";
                };
                mc.player.displayClientMessage(Component.literal("DPS Mode: " + modeName), true);
            }
            while (vlKey.consumeClick()) {
                config.vlMode = !config.vlMode;
                config.save();
                String vlLabel = config.vlMode ? "§dVL Mode: ON" : "§7VL Mode: OFF";
                mc.player.displayClientMessage(Component.literal(vlLabel), true);
            }
        }
    }
}
