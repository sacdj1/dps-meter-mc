package com.example.dpsmeter;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.IOException;

@SideOnly(Side.CLIENT)
public class DpsColorScreen extends GuiScreen {

    private static final int FW = 200;
    private static final int GAP = 36;

    private final GuiScreen parent;
    private final DpsConfig cfg;

    private GuiTextField bgField, activeField, inactiveField;
    private int bgY, activeY, inactiveY;

    public DpsColorScreen(GuiScreen parent) {
        this.parent = parent;
        this.cfg = DpsMeter.config;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int cx = width / 2;
        bgY       = height / 2 - 50;
        activeY   = bgY + GAP;
        inactiveY = activeY + GAP;

        bgField = new GuiTextField(0, fontRenderer, cx - FW / 2, bgY, FW, 20);
        bgField.setMaxStringLength(8);
        bgField.setText(String.format("%08X", cfg.bgColor));

        activeField = new GuiTextField(1, fontRenderer, cx - FW / 2, activeY, FW, 20);
        activeField.setMaxStringLength(8);
        activeField.setText(String.format("%08X", cfg.activeColor));

        inactiveField = new GuiTextField(2, fontRenderer, cx - FW / 2, inactiveY, FW, 20);
        inactiveField.setMaxStringLength(8);
        inactiveField.setText(String.format("%08X", cfg.inactiveColor));

        buttonList.add(new GuiButton(0, cx - 50, inactiveY + 30, 100, 20, "Done"));
    }

    @Override
    public void updateScreen() {
        bgField.updateCursorCounter();
        activeField.updateCursorCounter();
        inactiveField.updateCursorCounter();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        bgField.mouseClicked(mx, my, button);
        activeField.mouseClicked(mx, my, button);
        inactiveField.mouseClicked(mx, my, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        super.keyTyped(c, key);
        bgField.textboxKeyTyped(c, key);
        activeField.textboxKeyTyped(c, key);
        inactiveField.textboxKeyTyped(c, key);
        parseBg(bgField.getText());
        parseActive(activeField.getText());
        parseInactive(inactiveField.getText());
    }

    @Override
    public void drawScreen(int mx, int my, float dt) {
        drawDefaultBackground();
        int cx = width / 2;

        drawCenteredString(fontRenderer, "HUD Colors", cx, bgY - 30, 0xFF00AA00);

        drawString(fontRenderer, "Background (AARRGGBB):", cx - FW / 2, bgY - 12, 0xAAAAAA);
        bgField.drawTextBox();
        Gui.drawRect(cx + FW / 2 + 4, bgY + 1, cx + FW / 2 + 22, bgY + 19, cfg.bgColor);

        drawString(fontRenderer, "Active Color (AARRGGBB):", cx - FW / 2, activeY - 12, 0xAAAAAA);
        activeField.drawTextBox();
        Gui.drawRect(cx + FW / 2 + 4, activeY + 1, cx + FW / 2 + 22, activeY + 19, cfg.activeColor);

        drawString(fontRenderer, "Inactive Color (AARRGGBB):", cx - FW / 2, inactiveY - 12, 0xAAAAAA);
        inactiveField.drawTextBox();
        Gui.drawRect(cx + FW / 2 + 4, inactiveY + 1, cx + FW / 2 + 22, inactiveY + 19, cfg.inactiveColor);

        super.drawScreen(mx, my, dt);

        DpsHudRenderer.render(new ScaledResolution(mc));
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
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) close();
    }

    private void close() {
        cfg.save();
        mc.displayGuiScreen(parent);
    }

    @Override
    public void onGuiClosed() {
        cfg.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
