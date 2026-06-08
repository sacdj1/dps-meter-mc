package com.example.dpsmeter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DpsMainMenuScreen extends Screen {

    private final Screen parent;

    public DpsMainMenuScreen(Screen parent) {
        super(Component.literal("DPS Meter"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;

        addRenderableWidget(Button.builder(
                        Component.translatable("dps_meter.menu.position"),
                        btn -> Minecraft.getInstance().setScreen(new DpsPositionScreen(this)))
                .bounds(cx - 120, cy - 24, 240, 24)
                .build());

        addRenderableWidget(Button.builder(
                        Component.translatable("dps_meter.menu.settings"),
                        btn -> Minecraft.getInstance().setScreen(DpsConfigScreen.create(this)))
                .bounds(cx - 120, cy + 4, 240, 24)
                .build());

        addRenderableWidget(Button.builder(
                        Component.literal("Colors"),
                        btn -> Minecraft.getInstance().setScreen(new DpsColorScreen(this)))
                .bounds(cx - 120, cy + 32, 240, 24)
                .build());

        addRenderableWidget(Button.builder(
                        Component.translatable("gui.back"),
                        btn -> onClose())
                .bounds(cx - 60, cy + 62, 120, 20)
                .build());
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC0101010);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        int cy = height / 2;
        context.drawCenteredString(font, Component.literal("DPS Meter"), cx, cy - 52, 0xFF00AA00);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
