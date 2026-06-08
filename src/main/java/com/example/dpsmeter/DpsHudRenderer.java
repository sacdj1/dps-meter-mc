package com.example.dpsmeter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class DpsHudRenderer {

    public static void render(ScaledResolution resolution) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        if (mc.gameSettings.hideGUI) return;

        DpsConfig cfg = DpsMeter.config;
        float dps = DpsMeter.tracker.getDps();

        String modeTag;
        switch (cfg.dpsMode) {
            case TEAM:   modeTag = " [T]"; break;
            case SOLO:   modeTag = " [S]"; break;
            default:     modeTag = " [H]"; break;
        }
        if (cfg.vlMode) modeTag += "[VL]";
        String label = (dps >= 1000f
                ? String.format("DPS: %.2fk", dps / 1000f)
                : String.format("DPS: %.1f", dps)) + modeTag;

        int textW = mc.fontRenderer.getStringWidth(label);
        int textH = mc.fontRenderer.FONT_HEIGHT;

        int elemW = (int) Math.ceil(textW * cfg.scale) + 10;
        int elemH = (int) Math.ceil(textH * cfg.scale) + 4;

        int sw = resolution.getScaledWidth();
        int sh = resolution.getScaledHeight();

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

        GlStateManager.pushMatrix();
        GlStateManager.translate(rx, ry, 0.0f);
        GlStateManager.scale(cfg.scale, cfg.scale, 1.0f);

        Gui.drawRect(-3, -2, textW + 5, textH + 2, cfg.bgColor);

        int color = dps > 0 ? cfg.activeColor : cfg.inactiveColor;
        mc.fontRenderer.drawStringWithShadow(label, 0, 0, color);

        GlStateManager.popMatrix();
    }
}
