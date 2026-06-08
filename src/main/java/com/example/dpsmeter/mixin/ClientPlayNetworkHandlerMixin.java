package com.example.dpsmeter.mixin;

import com.example.dpsmeter.DpsMeter;
import com.example.dpsmeter.DpsConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {

    private static final Map<Integer, Long> seenIds = new HashMap<>();
    private static final long DEDUP_WINDOW_MS = 500L;
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern PERCENT_PATTERN = Pattern.compile("([+-]?\\d+(?:\\.\\d+)?)\\s*%");

    @Inject(method = "onEntityTrackerUpdate", at = @At("RETURN"))
    private void onEntityTrackerUpdate(EntityTrackerUpdateS2CPacket packet, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        Entity entity = client.world.getEntityById(packet.id());
        if (!(entity instanceof ArmorStandEntity armorStand)) return;
        if (!armorStand.isInvisible()) return;

        DpsConfig.DpsMode mode = DpsMeter.config.dpsMode;
        if (mode == DpsConfig.DpsMode.SOLO) {
            if (client.player.squaredDistanceTo(armorStand) > 64.0) return;
        } else if (mode == DpsConfig.DpsMode.ON_HIT) {
            long now = System.currentTimeMillis();
            boolean matched = false;
            for (DpsMeter.HitRecord h : DpsMeter.recentHits) {
                if (h.isNear(armorStand.getX(), armorStand.getY(), armorStand.getZ(), now)) {
                    matched = true;
                    break;
                }
            }
            if (!matched) return;
        }

        List<DataTracker.SerializedEntry<?>> entries = packet.trackedValues();
        if (entries == null) return;

        double vlMin = 0, vlMax = Double.MAX_VALUE;
        if (DpsMeter.config.vlMode) {
            double base = client.player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
            double armorMult = 1.0 + getArmorDamagePct(client.player);
            double effective = base * armorMult;
            vlMin = effective * 0.2;
            vlMax = effective * 4.0;
        }

        for (DataTracker.SerializedEntry<?> entry : entries) {
            Float damage = tryExtractDamage(entry);
            if (damage == null) continue;

            if (DpsMeter.config.vlMode && (damage < vlMin || damage > vlMax)) continue;

            long now = System.currentTimeMillis();
            Long lastSeen = seenIds.get(packet.id());
            if (lastSeen != null && (now - lastSeen) < DEDUP_WINDOW_MS) continue;

            seenIds.put(packet.id(), now);
            DpsMeter.tracker.addDamage(damage);

            if (seenIds.size() > 512) {
                Iterator<Map.Entry<Integer, Long>> it = seenIds.entrySet().iterator();
                while (it.hasNext()) {
                    if (now - it.next().getValue() > 10_000L) it.remove();
                }
            }
        }
    }

    private static double getArmorDamagePct(PlayerEntity player) {
        double total = 0.0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) continue;
            ItemStack armor = player.getEquippedStack(slot);
            if (armor.isEmpty()) continue;
            LoreComponent lore = armor.get(DataComponentTypes.LORE);
            if (lore == null) continue;
            for (Text line : lore.lines()) {
                String text = line.getString().toLowerCase();
                if (!text.contains("damage") && !text.contains("dmg")
                        && !text.contains("atk") && !text.contains("attack")) continue;
                Matcher m = PERCENT_PATTERN.matcher(text);
                if (m.find()) {
                    try { total += Double.parseDouble(m.group(1)) / 100.0; }
                    catch (NumberFormatException ignored) {}
                }
            }
        }
        return total;
    }

    @SuppressWarnings("unchecked")
    private static Float tryExtractDamage(DataTracker.SerializedEntry<?> entry) {
        Object value = entry.value();
        if (!(value instanceof Optional<?> opt)) return null;
        if (opt.isEmpty()) return null;
        if (!(opt.get() instanceof Text text)) return null;

        String raw = text.getString();
        String stripped = raw.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
        Matcher m = NUMBER_PATTERN.matcher(stripped);
        if (!m.find()) return null;

        try {
            float damage = Float.parseFloat(m.group());
            return damage > 0f ? damage : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
