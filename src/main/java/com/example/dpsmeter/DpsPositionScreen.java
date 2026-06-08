package com.example.dpsmeter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DpsPositionScreen extends Screen {

    private static final int SLIDER_W = 340;
    private static final int SLIDER_H = 24;
    private static final int FIELD_W  = 70;
    private static final int PAD      = 6;

    private final Screen parent;
    private final DpsConfig cfg;

    private ValueSlider xSlider;
    private ValueSlider ySlider;
    private ValueSlider scaleSlider;
    private EditBox xField;
    private EditBox yField;
    private EditBox scaleField;

    private int anchorIndex;

    public DpsPositionScreen(Screen parent) {
        super(Component.translatable("dps_meter.position.title"));
        this.parent = parent;
        this.cfg = DpsMeter.config;
        this.anchorIndex = cfg.anchor.ordinal();
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int startY = height / 2 - 10;

        int btnY = startY - SLIDER_H - PAD - SLIDER_H - PAD - SLIDER_H - PAD - SLIDER_H - PAD;
        addRenderableWidget(Button.builder(
                        anchorLabel(),
                        btn -> {
                            anchorIndex = (anchorIndex + 1) % Anchor.values().length;
                            cfg.anchor = Anchor.values()[anchorIndex];
                            btn.setMessage(anchorLabel());
                        })
                .bounds(centerX - SLIDER_W / 2, btnY, SLIDER_W + PAD + FIELD_W, SLIDER_H)
                .build());

        int rowY = btnY + SLIDER_H + PAD;
        xSlider = new ValueSlider(
                centerX - SLIDER_W / 2, rowY, SLIDER_W, SLIDER_H,
                Component.translatable("dps_meter.config.x"),
                -2000, 4000, cfg.x) {
            @Override protected void onValueChange(int v) {
                cfg.x = v;
                xField.setValue(String.valueOf(v));
            }
        };
        addRenderableWidget(xSlider);

        xField = new EditBox(font, centerX - SLIDER_W / 2 + SLIDER_W + PAD, rowY, FIELD_W, SLIDER_H, Component.empty());
        xField.setValue(String.valueOf(cfg.x));
        xField.setResponder(s -> parseAndApplyX(s));
        addRenderableWidget(xField);

        rowY += SLIDER_H + PAD;
        ySlider = new ValueSlider(
                centerX - SLIDER_W / 2, rowY, SLIDER_W, SLIDER_H,
                Component.translatable("dps_meter.config.y"),
                -2000, 4000, cfg.y) {
            @Override protected void onValueChange(int v) {
                cfg.y = v;
                yField.setValue(String.valueOf(v));
            }
        };
        addRenderableWidget(ySlider);

        yField = new EditBox(font, centerX - SLIDER_W / 2 + SLIDER_W + PAD, rowY, FIELD_W, SLIDER_H, Component.empty());
        yField.setValue(String.valueOf(cfg.y));
        yField.setResponder(s -> parseAndApplyY(s));
        addRenderableWidget(yField);

        rowY += SLIDER_H + PAD;
        scaleSlider = new ValueSlider(
                centerX - SLIDER_W / 2, rowY, SLIDER_W, SLIDER_H,
                Component.translatable("dps_meter.config.scale"),
                25, 800, Math.round(cfg.scale * 100)) {
            @Override protected void onValueChange(int v) {
                cfg.scale = v / 100f;
                scaleField.setValue(String.format("%.2f", cfg.scale));
            }
            @Override protected String valueLabel(int v) { return String.format("%.2f", v / 100f); }
        };
        addRenderableWidget(scaleSlider);

        scaleField = new EditBox(font, centerX - SLIDER_W / 2 + SLIDER_W + PAD, rowY, FIELD_W, SLIDER_H, Component.empty());
        scaleField.setValue(String.format("%.2f", cfg.scale));
        scaleField.setResponder(s -> parseAndApplyScale(s));
        addRenderableWidget(scaleField);

        rowY += SLIDER_H + PAD + PAD;
        addRenderableWidget(Button.builder(
                        Component.translatable("gui.done"),
                        btn -> onClose())
                .bounds(centerX - 80, rowY, 160, 20)
                .build());
    }

    private void parseAndApplyX(String s) {
        try { int v = Math.max(-2000, Math.min(4000, Integer.parseInt(s.trim()))); cfg.x = v; xSlider.setValueSilent(v); } catch (NumberFormatException ignored) {}
    }

    private void parseAndApplyY(String s) {
        try { int v = Math.max(-2000, Math.min(4000, Integer.parseInt(s.trim()))); cfg.y = v; ySlider.setValueSilent(v); } catch (NumberFormatException ignored) {}
    }

    private void parseAndApplyScale(String s) {
        try { float v = Math.max(0.25f, Math.min(8.0f, Float.parseFloat(s.trim()))); cfg.scale = v; scaleSlider.setValueSilent(Math.round(v * 100)); } catch (NumberFormatException ignored) {}
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        DpsHudRenderer.render(context, null);
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredString(font, Component.translatable("dps_meter.position.title"), width / 2, 7, 0xFF00AA00);
        super.render(context, mouseX, mouseY, delta);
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

    private Component anchorLabel() {
        return Component.literal("Anchor: " + Anchor.values()[anchorIndex].getDisplayName());
    }

    abstract static class ValueSlider extends AbstractSliderButton {
        private final int min;
        private final int max;
        private final String prefix;

        ValueSlider(int x, int y, int width, int height, Component label, int min, int max, int initial) {
            super(x, y, width, height, label, (double)(initial - min) / (max - min));
            this.min = min;
            this.max = max;
            this.prefix = label.getString() + ": ";
            updateMessage();
        }

        private int intValue() { return min + (int) Math.round(value * (max - min)); }
        protected String valueLabel(int v) { return String.valueOf(v); }

        @Override protected void updateMessage() { setMessage(Component.literal(prefix + valueLabel(intValue()))); }
        @Override protected void applyValue() { onValueChange(intValue()); }
        protected abstract void onValueChange(int value);

        void setValueSilent(int v) {
            value = Math.max(0.0, Math.min(1.0, (double)(v - min) / (max - min)));
            updateMessage();
        }
    }
}
