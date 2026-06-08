package com.example.dpsmeter;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class DpsHudRenderer {

    public static void render(GuiGraphics context, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        if (deltaTracker != null && client.options.hideGui) return;

        DpsConfig cfg = DpsMeter.config;
        float dps = DpsMeter.tracker.getDps();
        String modeTag = switch (cfg.dpsMode) {
            case TEAM   -> " [T]";
            case SOLO   -> " [S]";
            case ON_HIT -> " [H]";
        };
        if (cfg.vlMode) modeTag += "[VL]";
        String label = (dps >= 1000f
                ? String.format("DPS: %.2fk", dps / 1000f)
                : String.format("DPS: %.1f", dps)) + modeTag;

        int textW = client.font.width(label);
        int textH = client.font.lineHeight;

        int elemW = (int) Math.ceil(textW * cfg.scale) + 10;
        int elemH = (int) Math.ceil(textH * cfg.scale) + 4;

        int sw = client.getWindow().getGuiScaledWidth();
        int sh = client.getWindow().getGuiScaledHeight();

        float rx;
        if (cfg.anchor.isCenterH()) {
            rx = (sw - elemW) / 2f + cfg.x;
        } else if (cfg.anchor.isRight()) {
            rx = sw - elemW - cfg.x;
        } else {
            rx = cfg.x;
        }

        float ry;
        if (cfg.anchor.isCenterV()) {
            ry = (sh - elemH) / 2f + cfg.y;
        } else if (cfg.anchor.isBottom()) {
            ry = sh - elemH - cfg.y;
        } else {
            ry = cfg.y;
        }

        context.pose().pushMatrix();
        context.pose().translate(rx, ry);
        context.pose().scale(cfg.scale, cfg.scale);

        context.fill(-3, -2, textW + 5, textH + 2, cfg.bgColor);

        int color = dps > 0 ? cfg.activeColor : cfg.inactiveColor;
        context.drawString(client.font, label, 0, 0, color);

        context.pose().popMatrix();
    }
}
