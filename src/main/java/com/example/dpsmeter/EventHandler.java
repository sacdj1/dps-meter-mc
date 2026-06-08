package com.example.dpsmeter;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SideOnly(Side.CLIENT)
public class EventHandler {

    private static final class HitRecord {
        final double x, y, z;
        final long timeMs;
        HitRecord(double x, double y, double z, long timeMs) {
            this.x = x; this.y = y; this.z = z; this.timeMs = timeMs;
        }
        boolean isNear(double ex, double ey, double ez, long now) {
            if (now - timeMs > 800L) return false;
            double dx = ex - x, dz = ez - z, dy = ey - y;
            return dx * dx + dz * dz < 36.0 && Math.abs(dy) < 5.0;
        }
    }

    private final List<HitRecord> recentHits = new ArrayList<>();
    private final Map<Integer, double[]> trackedArrows = new HashMap<>();
    private final Map<Integer, Long> seenIds = new HashMap<>();
    private static final long DEDUP_WINDOW_MS = 500L;
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern PERCENT_PATTERN = Pattern.compile("([+-]?\\d+(?:\\.\\d+)?)\\s*%");

    private boolean wasVPressed = false;
    private boolean wasNPressed = false;

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || event.getEntityPlayer() != mc.player) return;
        Entity target = event.getTarget();
        recentHits.add(new HitRecord(target.posX, target.posY, target.posZ, System.currentTimeMillis()));
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) return;

        DpsMeter.tracker.tick();

        long now = System.currentTimeMillis();

        // Clean old hit records
        Iterator<HitRecord> hitIt = recentHits.iterator();
        while (hitIt.hasNext()) {
            if (now - hitIt.next().timeMs > 2000L) hitIt.remove();
        }

        // Arrow tracking for ON_HIT mode
        if (DpsMeter.config.dpsMode == DpsConfig.DpsMode.ON_HIT) {
            Map<Integer, double[]> liveArrows = new HashMap<>();
            for (Entity entity : mc.world.loadedEntityList) {
                if (!(entity instanceof EntityArrow)) continue;
                EntityArrow arrow = (EntityArrow) entity;
                if (arrow.shootingEntity != mc.player) continue;
                liveArrows.put(arrow.getEntityId(), new double[]{arrow.posX, arrow.posY, arrow.posZ});
            }
            for (Map.Entry<Integer, double[]> entry : trackedArrows.entrySet()) {
                if (!liveArrows.containsKey(entry.getKey())) {
                    double[] pos = entry.getValue();
                    recentHits.add(new HitRecord(pos[0], pos[1], pos[2], now));
                }
            }
            trackedArrows.clear();
            trackedArrows.putAll(liveArrows);
        } else {
            trackedArrows.clear();
        }

        // Key toggles (only when in game, no GUI open)
        if (mc.currentScreen == null) {
            boolean vPressed = Keyboard.isKeyDown(Keyboard.KEY_V);
            if (vPressed && !wasVPressed) {
                DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                DpsMeter.config.dpsMode = modes[(DpsMeter.config.dpsMode.ordinal() + 1) % modes.length];
                DpsMeter.config.save();
                String modeName;
                switch (DpsMeter.config.dpsMode) {
                    case TEAM:   modeName = "§aTeam"; break;
                    case SOLO:   modeName = "§eSolo"; break;
                    default:     modeName = "§bOn Hit"; break;
                }
                mc.player.sendStatusMessage(
                        new net.minecraft.util.text.TextComponentString("DPS Mode: " + modeName), true);
            }
            wasVPressed = vPressed;

            boolean nPressed = Keyboard.isKeyDown(Keyboard.KEY_N);
            if (nPressed && !wasNPressed) {
                DpsMeter.config.vlMode = !DpsMeter.config.vlMode;
                DpsMeter.config.save();
                String vlLabel = DpsMeter.config.vlMode ? "§dVL Mode: ON" : "§7VL Mode: OFF";
                mc.player.sendStatusMessage(
                        new net.minecraft.util.text.TextComponentString(vlLabel), true);
            }
            wasNPressed = nPressed;
        } else {
            wasVPressed = false;
            wasNPressed = false;
        }

        // Pre-compute VL damage range
        double vlMin = 0, vlMax = Double.MAX_VALUE;
        if (DpsMeter.config.vlMode) {
            double base = mc.player.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
            double armorMult = 1.0 + getArmorDamagePct(mc);
            double effective = base * armorMult;
            vlMin = effective * 0.2;
            vlMax = effective * 4.0;
        }

        for (Entity entity : mc.world.loadedEntityList) {
            if (!(entity instanceof EntityArmorStand)) continue;
            EntityArmorStand stand = (EntityArmorStand) entity;
            if (!stand.isInvisible()) continue;
            if (!stand.hasCustomName()) continue;

            DpsConfig.DpsMode mode = DpsMeter.config.dpsMode;
            if (mode == DpsConfig.DpsMode.SOLO) {
                double dx = mc.player.posX - stand.posX;
                double dy = mc.player.posY - stand.posY;
                double dz = mc.player.posZ - stand.posZ;
                if (dx * dx + dy * dy + dz * dz > 64.0) continue;
            } else if (mode == DpsConfig.DpsMode.ON_HIT) {
                boolean matched = false;
                for (HitRecord h : recentHits) {
                    if (h.isNear(stand.posX, stand.posY, stand.posZ, now)) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) continue;
            }

            int id = stand.getEntityId();
            Long lastSeen = seenIds.get(id);
            if (lastSeen != null && (now - lastSeen) < DEDUP_WINDOW_MS) continue;

            String name = stand.getCustomNameTag();
            name = name.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
            Matcher m = NUMBER_PATTERN.matcher(name);
            if (!m.find()) continue;

            try {
                float damage = Float.parseFloat(m.group());
                if (damage <= 0f) continue;

                if (DpsMeter.config.vlMode && (damage < vlMin || damage > vlMax)) continue;

                seenIds.put(id, now);
                DpsMeter.tracker.addDamage(damage);
            } catch (NumberFormatException ignored) {}
        }

        if (seenIds.size() > 512) {
            Iterator<Map.Entry<Integer, Long>> it = seenIds.entrySet().iterator();
            while (it.hasNext()) {
                if (now - it.next().getValue() > 10_000L) it.remove();
            }
        }
    }

    private static double getArmorDamagePct(Minecraft mc) {
        double total = 0.0;
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot == EntityEquipmentSlot.MAINHAND || slot == EntityEquipmentSlot.OFFHAND) continue;
            ItemStack armor = mc.player.getItemStackFromSlot(slot);
            if (armor.isEmpty()) continue;
            if (!armor.hasTagCompound()) continue;
            NBTTagCompound display = armor.getTagCompound().getCompoundTag("display");
            if (display == null || !display.hasKey("Lore")) continue;
            NBTTagList lore = display.getTagList("Lore", 8);
            for (int i = 0; i < lore.tagCount(); i++) {
                String line = lore.getStringTagAt(i).toLowerCase();
                line = line.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
                if (!line.contains("damage") && !line.contains("dmg")
                        && !line.contains("atk") && !line.contains("attack")) continue;
                Matcher m = PERCENT_PATTERN.matcher(line);
                if (m.find()) {
                    try { total += Double.parseDouble(m.group(1)) / 100.0; }
                    catch (NumberFormatException ignored) {}
                }
            }
        }
        return total;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        DpsHudRenderer.render(event.getResolution());
    }
}
