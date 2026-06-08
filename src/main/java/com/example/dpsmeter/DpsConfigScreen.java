package com.example.dpsmeter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DpsConfigScreen extends Screen {

    private final Screen parent;
    private final DpsConfig cfg;

    private Button modeBtn;
    private Button vlBtn;

    public DpsConfigScreen(Screen parent) {
        super(Component.translatable("dps_meter.config.title"));
        this.parent = parent;
        this.cfg = DpsMeter.config;
    }

    public static Screen create(Screen parent) {
        return new DpsConfigScreen(parent);
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int baseY = height / 2 - 64;
        int bw = 20;
        int fw = 160;

        addRenderableWidget(Button.builder(Component.literal("<"),
                btn -> { cfg.windowSeconds = Math.max(1, cfg.windowSeconds - 1); })
                .bounds(cx - 102, baseY, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),
                btn -> { cfg.windowSeconds = Math.min(60, cfg.windowSeconds + 1); })
                .bounds(cx + 82, baseY, bw, 20).build());

        int row = baseY + 28;
        modeBtn = addRenderableWidget(Button.builder(
                Component.literal(modeLabel(cfg.dpsMode)),
                btn -> {
                    DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                    cfg.dpsMode = modes[(cfg.dpsMode.ordinal() + 1) % modes.length];
                    btn.setMessage(Component.literal(modeLabel(cfg.dpsMode)));
                })
                .bounds(cx - fw / 2, row, fw, 20).build());

        row += 28;
        vlBtn = addRenderableWidget(Button.builder(
                Component.literal(vlLabel(cfg.vlMode)),
                btn -> {
                    cfg.vlMode = !cfg.vlMode;
                    btn.setMessage(Component.literal(vlLabel(cfg.vlMode)));
                })
                .bounds(cx - fw / 2, row, fw, 20).build());

        row += 28;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),
                btn -> onClose())
                .bounds(cx - 50, row, 100, 20).build());
    }

    private static String modeLabel(DpsConfig.DpsMode mode) {
        return switch (mode) {
            case TEAM   -> "Mode: Team [T]";
            case SOLO   -> "Mode: Solo [S]";
            case ON_HIT -> "Mode: On Hit [H]";
        };
    }

    private static String vlLabel(boolean vl) {
        return vl ? "VL Mode: ON" : "VL Mode: OFF";
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        int baseY = height / 2 - 64;
        context.drawCenteredString(font, Component.translatable("dps_meter.config.title"), cx, baseY - 18, 0xFFFFFF);
        context.drawCenteredString(font, Component.literal("Window: " + cfg.windowSeconds + "s"), cx, baseY + 5, 0xFFAAAAAA);
        DpsHudRenderer.renderOverScreen(context);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        cfg.save();
        Minecraft.getInstance().setScreen(parent);
    }
}
