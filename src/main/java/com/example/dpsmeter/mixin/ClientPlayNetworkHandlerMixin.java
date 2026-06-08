package com.example.dpsmeter.mixin;

import com.example.dpsmeter.DpsMeter;
import com.example.dpsmeter.DpsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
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

@Mixin(ClientPacketListener.class)
public class ClientPlayNetworkHandlerMixin {

    private static final Map<Integer, Long> seenIds = new HashMap<>();
    private static final long DEDUP_WINDOW_MS = 500L;
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern PERCENT_PATTERN = Pattern.compile("([+-]?\\d+(?:\\.\\d+)?)\\s*%");

    @Inject(method = "handleSetEntityData", at = @At("RETURN"))
    private void onHandleSetEntityData(ClientboundSetEntityDataPacket packet, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;

        Entity entity = client.level.getEntity(packet.id());
        if (!(entity instanceof ArmorStand armorStand)) return;
        if (!armorStand.isInvisible()) return;

        DpsConfig.DpsMode mode = DpsMeter.config.dpsMode;
        if (mode == DpsConfig.DpsMode.SOLO) {
            if (client.player.distanceToSqr(armorStand) > 64.0) return;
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
        // TEAM: no filter

        List<SynchedEntityData.DataValue<?>> entries = packet.packedItems();
        if (entries == null) return;

        // Pre-compute VL damage range once per packet
        double vlMin = 0, vlMax = Double.MAX_VALUE;
        if (DpsMeter.config.vlMode) {
            double base = client.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            double armorMult = 1.0 + getArmorDamagePct(client.player);
            double effective = base * armorMult;
            vlMin = effective * 0.2;
            vlMax = effective * 4.0; // covers crits, enchants, RNG spikes
        }

        for (SynchedEntityData.DataValue<?> entry : entries) {
            Float damage = tryExtractDamage(entry);
            if (damage == null) continue;

            // VL mode: filter by weapon+armor damage range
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

    // Scans armor lore for ±X% damage modifiers (e.g. "+15% Damage", "-10% DMG")
    private static double getArmorDamagePct(Player player) {
        double total = 0.0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) continue;
            ItemStack armor = player.getItemBySlot(slot);
            if (armor.isEmpty()) continue;
            ItemLore lore = armor.get(DataComponents.LORE);
            if (lore == null) continue;
            for (Component line : lore.lines()) {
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
    private static Float tryExtractDamage(SynchedEntityData.DataValue<?> entry) {
        Object value = entry.value();
        if (!(value instanceof Optional<?> opt)) return null;
        if (opt.isEmpty()) return null;
        if (!(opt.get() instanceof Component text)) return null;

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
