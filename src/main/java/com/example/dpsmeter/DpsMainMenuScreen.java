package com.example.dpsmeter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class DpsMainMenuScreen extends Screen {

    private final Screen parent;

    public DpsMainMenuScreen(Screen parent) {
        super(Text.literal("DPS Meter"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;

        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("dps_meter.menu.position"),
                        btn -> MinecraftClient.getInstance().setScreen(new DpsPositionScreen(this)))
                .dimensions(cx - 120, cy - 24, 240, 24)
                .build());

        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("dps_meter.menu.settings"),
                        btn -> MinecraftClient.getInstance().setScreen(DpsConfigScreen.create(this)))
                .dimensions(cx - 120, cy + 4, 240, 24)
                .build());

        addDrawableChild(ButtonWidget.builder(
                        Text.literal("Colors"),
                        btn -> MinecraftClient.getInstance().setScreen(new DpsColorScreen(this)))
                .dimensions(cx - 120, cy + 32, 240, 24)
                .build());

        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("gui.back"),
                        btn -> close())
                .dimensions(cx - 60, cy + 62, 120, 20)
                .build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("DPS Meter"), width / 2, height / 2 - 52, 0xFF00AA00);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}
