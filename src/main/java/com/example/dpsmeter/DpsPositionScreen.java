package com.example.dpsmeter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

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
    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private TextFieldWidget scaleField;

    private int anchorIndex;

    private boolean xFieldFocused = false;
    private boolean yFieldFocused = false;
    private boolean scaleFieldFocused = false;

    public DpsPositionScreen(Screen parent) {
        super(Text.translatable("dps_meter.position.title"));
        this.parent = parent;
        this.cfg = DpsMeter.config;
        this.anchorIndex = cfg.anchor.ordinal();
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int startY = height / 2 - 10;

        int btnY = startY - SLIDER_H - PAD - SLIDER_H - PAD - SLIDER_H - PAD - SLIDER_H - PAD;
        addDrawableChild(ButtonWidget.builder(
                        anchorLabel(),
                        btn -> {
                            anchorIndex = (anchorIndex + 1) % Anchor.values().length;
                            cfg.anchor = Anchor.values()[anchorIndex];
                            btn.setMessage(anchorLabel());
                        })
                .dimensions(centerX - SLIDER_W / 2, btnY, SLIDER_W + PAD + FIELD_W, SLIDER_H)
                .build());

        int rowY = btnY + SLIDER_H + PAD;
        xSlider = new ValueSlider(
                centerX - SLIDER_W / 2, rowY, SLIDER_W, SLIDER_H,
                Text.translatable("dps_meter.config.x"),
                -2000, 4000, cfg.x) {
            @Override protected void onValueChange(int v) {
                cfg.x = v;
                if (!xFieldFocused) xField.setText(String.valueOf(v));
            }
        };
        addDrawableChild(xSlider);

        xField = new TextFieldWidget(textRenderer, centerX - SLIDER_W / 2 + SLIDER_W + PAD, rowY, FIELD_W, SLIDER_H, Text.empty());
        xField.setText(String.valueOf(cfg.x));
        xField.setChangedListener(s -> { if (xFieldFocused) parseAndApplyX(s); });
        addDrawableChild(xField);

        rowY += SLIDER_H + PAD;
        ySlider = new ValueSlider(
                centerX - SLIDER_W / 2, rowY, SLIDER_W, SLIDER_H,
                Text.translatable("dps_meter.config.y"),
                -2000, 4000, cfg.y) {
            @Override protected void onValueChange(int v) {
                cfg.y = v;
                if (!yFieldFocused) yField.setText(String.valueOf(v));
            }
        };
        addDrawableChild(ySlider);

        yField = new TextFieldWidget(textRenderer, centerX - SLIDER_W / 2 + SLIDER_W + PAD, rowY, FIELD_W, SLIDER_H, Text.empty());
        yField.setText(String.valueOf(cfg.y));
        yField.setChangedListener(s -> { if (yFieldFocused) parseAndApplyY(s); });
        addDrawableChild(yField);

        rowY += SLIDER_H + PAD;
        scaleSlider = new ValueSlider(
                centerX - SLIDER_W / 2, rowY, SLIDER_W, SLIDER_H,
                Text.translatable("dps_meter.config.scale"),
                25, 800, Math.round(cfg.scale * 100)) {
            @Override protected void onValueChange(int v) {
                cfg.scale = v / 100f;
                if (!scaleFieldFocused) scaleField.setText(String.format("%.2f", cfg.scale));
            }
            @Override protected String valueLabel(int v) { return String.format("%.2f", v / 100f); }
        };
        addDrawableChild(scaleSlider);

        scaleField = new TextFieldWidget(textRenderer, centerX - SLIDER_W / 2 + SLIDER_W + PAD, rowY, FIELD_W, SLIDER_H, Text.empty());
        scaleField.setText(String.format("%.2f", cfg.scale));
        scaleField.setChangedListener(s -> { if (scaleFieldFocused) parseAndApplyScale(s); });
        addDrawableChild(scaleField);

        rowY += SLIDER_H + PAD + PAD;
        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("gui.done"),
                        btn -> close())
                .dimensions(centerX - 80, rowY, 160, 20)
                .build());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        xFieldFocused     = xField.isMouseOver(mx, my);
        yFieldFocused     = yField.isMouseOver(mx, my);
        scaleFieldFocused = scaleField.isMouseOver(mx, my);
        return super.mouseClicked(mx, my, button);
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
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("dps_meter.position.title"), width / 2, 10, 0xFF00AA00);
        DpsHudRenderer.render(context, null);
    }

    @Override
    public void close() {
        cfg.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }

    private Text anchorLabel() {
        return Text.literal("Anchor: " + Anchor.values()[anchorIndex].getDisplayName());
    }

    abstract static class ValueSlider extends SliderWidget {
        private final int min;
        private final int max;
        private final String prefix;

        ValueSlider(int x, int y, int width, int height, Text label, int min, int max, int initial) {
            super(x, y, width, height, label, (double)(initial - min) / (max - min));
            this.min = min;
            this.max = max;
            this.prefix = label.getString() + ": ";
            updateMessage();
        }

        private int intValue() { return min + (int) Math.round(value * (max - min)); }
        protected String valueLabel(int v) { return String.valueOf(v); }

        @Override protected void updateMessage() { setMessage(Text.literal(prefix + valueLabel(intValue()))); }
        @Override protected void applyValue() { onValueChange(intValue()); }
        protected abstract void onValueChange(int value);

        void setValueSilent(int v) {
            value = Math.max(0.0, Math.min(1.0, (double)(v - min) / (max - min)));
            updateMessage();
        }
    }
}
