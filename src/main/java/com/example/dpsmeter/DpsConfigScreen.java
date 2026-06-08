package com.example.dpsmeter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class DpsConfigScreen extends Screen {

    private final Screen parent;
    private final DpsConfig cfg;

    private ButtonWidget modeBtn;
    private ButtonWidget vlBtn;

    public DpsConfigScreen(Screen parent) {
        super(Text.translatable("dps_meter.config.title"));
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

        addDrawableChild(ButtonWidget.builder(Text.literal("<"),
                btn -> { cfg.windowSeconds = Math.max(1, cfg.windowSeconds - 1); })
                .dimensions(cx - 102, baseY, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"),
                btn -> { cfg.windowSeconds = Math.min(60, cfg.windowSeconds + 1); })
                .dimensions(cx + 82, baseY, bw, 20).build());

        int row = baseY + 28;
        modeBtn = addDrawableChild(ButtonWidget.builder(
                Text.literal(modeLabel(cfg.dpsMode)),
                btn -> {
                    DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                    cfg.dpsMode = modes[(cfg.dpsMode.ordinal() + 1) % modes.length];
                    btn.setMessage(Text.literal(modeLabel(cfg.dpsMode)));
                })
                .dimensions(cx - fw / 2, row, fw, 20).build());

        row += 28;
        vlBtn = addDrawableChild(ButtonWidget.builder(
                Text.literal(vlLabel(cfg.vlMode)),
                btn -> {
                    cfg.vlMode = !cfg.vlMode;
                    btn.setMessage(Text.literal(vlLabel(cfg.vlMode)));
                })
                .dimensions(cx - fw / 2, row, fw, 20).build());

        row += 28;
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"),
                btn -> close())
                .dimensions(cx - 50, row, 100, 20).build());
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
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        int baseY = height / 2 - 64;
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("dps_meter.config.title"), cx, baseY - 18, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Window: " + cfg.windowSeconds + "s"), cx, baseY + 5, 0xFFAAAAAA);
        DpsHudRenderer.render(context, null);
    }

    @Override
    public void close() {
        cfg.save();
        MinecraftClient.getInstance().setScreen(parent);
    }
}
