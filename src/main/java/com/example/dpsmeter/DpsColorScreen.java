package com.example.dpsmeter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DpsColorScreen extends Screen {

    private static final int FW = 200;
    private static final int GAP = 36;

    private final Screen parent;
    private final DpsConfig cfg;
    private EditBox bgField, activeField, inactiveField;
    private int bgY, activeY, inactiveY;

    public DpsColorScreen(Screen parent) {
        super(Component.literal("HUD Colors"));
        this.parent = parent;
        this.cfg = DpsMeter.config;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        bgY       = height / 2 - 50;
        activeY   = bgY + GAP;
        inactiveY = activeY + GAP;

        bgField = new EditBox(font, cx - FW / 2, bgY, FW, 20, Component.empty());
        bgField.setValue(String.format("%08X", cfg.bgColor));
        bgField.setMaxLength(8);
        bgField.setResponder(s -> parseBg(s));
        addRenderableWidget(bgField);

        activeField = new EditBox(font, cx - FW / 2, activeY, FW, 20, Component.empty());
        activeField.setValue(String.format("%08X", cfg.activeColor));
        activeField.setMaxLength(8);
        activeField.setResponder(s -> parseActive(s));
        addRenderableWidget(activeField);

        inactiveField = new EditBox(font, cx - FW / 2, inactiveY, FW, 20, Component.empty());
        inactiveField.setValue(String.format("%08X", cfg.inactiveColor));
        inactiveField.setMaxLength(8);
        inactiveField.setResponder(s -> parseInactive(s));
        addRenderableWidget(inactiveField);

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> onClose())
                .bounds(cx - 60, inactiveY + 30, 120, 20).build());
    }

    private void parseBg(String s) {
        if (s.length() == 8) {
            try { cfg.bgColor = (int) Long.parseLong(s.trim(), 16); } catch (NumberFormatException ignored) {}
        }
    }

    private void parseActive(String s) {
        if (s.length() == 8) {
            try { cfg.activeColor = (int) Long.parseLong(s.trim(), 16); } catch (NumberFormatException ignored) {}
        }
    }

    private void parseInactive(String s) {
        if (s.length() == 8) {
            try { cfg.inactiveColor = (int) Long.parseLong(s.trim(), 16); } catch (NumberFormatException ignored) {}
        }
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mx, int my, float dt) {
        ctx.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(GuiGraphics ctx, int mx, int my, float dt) {
        DpsHudRenderer.render(ctx, null);
        super.render(ctx, mx, my, dt);
        int cx = width / 2;

        ctx.drawCenteredString(font, Component.literal("HUD Colors"), cx, bgY - 30, 0xFF00AA00);

        ctx.drawString(font, "Background (AARRGGBB):", cx - FW / 2, bgY - 12, 0xFFAAAAAA, false);
        ctx.fill(cx + FW / 2 + 4, bgY + 1, cx + FW / 2 + 22, bgY + 19, cfg.bgColor);

        ctx.drawString(font, "Active Color (AARRGGBB):", cx - FW / 2, activeY - 12, 0xFFAAAAAA, false);
        ctx.fill(cx + FW / 2 + 4, activeY + 1, cx + FW / 2 + 22, activeY + 19, cfg.activeColor);

        ctx.drawString(font, "Inactive Color (AARRGGBB):", cx - FW / 2, inactiveY - 12, 0xFFAAAAAA, false);
        ctx.fill(cx + FW / 2 + 4, inactiveY + 1, cx + FW / 2 + 22, inactiveY + 19, cfg.inactiveColor);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void onClose() {
        cfg.save();
        Minecraft.getInstance().setScreen(parent);
    }
}
