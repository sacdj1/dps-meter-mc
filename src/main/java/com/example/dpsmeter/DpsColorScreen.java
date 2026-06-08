package com.example.dpsmeter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class DpsColorScreen extends Screen {

    private static final int FW = 200;
    private static final int GAP = 36;

    private final Screen parent;
    private final DpsConfig cfg;
    private TextFieldWidget bgField, activeField, inactiveField;
    private int bgY, activeY, inactiveY;

    public DpsColorScreen(Screen parent) {
        super(Text.literal("HUD Colors"));
        this.parent = parent;
        this.cfg = DpsMeter.config;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        bgY       = height / 2 - 50;
        activeY   = bgY + GAP;
        inactiveY = activeY + GAP;

        bgField = new TextFieldWidget(textRenderer, cx - FW / 2, bgY, FW, 20, Text.empty());
        bgField.setText(String.format("%08X", cfg.bgColor));
        bgField.setMaxLength(8);
        bgField.setChangedListener(s -> parseBg(s));
        addDrawableChild(bgField);

        activeField = new TextFieldWidget(textRenderer, cx - FW / 2, activeY, FW, 20, Text.empty());
        activeField.setText(String.format("%08X", cfg.activeColor));
        activeField.setMaxLength(8);
        activeField.setChangedListener(s -> parseActive(s));
        addDrawableChild(activeField);

        inactiveField = new TextFieldWidget(textRenderer, cx - FW / 2, inactiveY, FW, 20, Text.empty());
        inactiveField.setText(String.format("%08X", cfg.inactiveColor));
        inactiveField.setMaxLength(8);
        inactiveField.setChangedListener(s -> parseInactive(s));
        addDrawableChild(inactiveField);

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), btn -> close())
                .dimensions(cx - 60, inactiveY + 30, 120, 20).build());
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
    public void renderBackground(DrawContext ctx, int mx, int my, float dt) {
        ctx.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float dt) {
        DpsHudRenderer.render(ctx, null);
        super.render(ctx, mx, my, dt);
        int cx = width / 2;

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("HUD Colors"), cx, bgY - 30, 0xFF00AA00);

        ctx.drawTextWithShadow(textRenderer, Text.literal("Background (AARRGGBB):"), cx - FW / 2, bgY - 12, 0xFFAAAAAA);
        ctx.fill(cx + FW / 2 + 4, bgY + 1, cx + FW / 2 + 22, bgY + 19, cfg.bgColor);

        ctx.drawTextWithShadow(textRenderer, Text.literal("Active Color (AARRGGBB):"), cx - FW / 2, activeY - 12, 0xFFAAAAAA);
        ctx.fill(cx + FW / 2 + 4, activeY + 1, cx + FW / 2 + 22, activeY + 19, cfg.activeColor);

        ctx.drawTextWithShadow(textRenderer, Text.literal("Inactive Color (AARRGGBB):"), cx - FW / 2, inactiveY - 12, 0xFFAAAAAA);
        ctx.fill(cx + FW / 2 + 4, inactiveY + 1, cx + FW / 2 + 22, inactiveY + 19, cfg.inactiveColor);
    }

    @Override
    public void close() {
        cfg.save();
        MinecraftClient.getInstance().setScreen(parent);
    }
}
