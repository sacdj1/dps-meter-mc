package com.example.dpsmeter;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class DpsConfigScreen extends GuiScreen {

    private final GuiScreen parent;
    private final DpsConfig cfg;

    private static final int BTN_ANCHOR    = 0;
    private static final int BTN_X_DEC     = 1;
    private static final int BTN_X_INC     = 2;
    private static final int BTN_Y_DEC     = 3;
    private static final int BTN_Y_INC     = 4;
    private static final int BTN_SCALE_DEC = 5;
    private static final int BTN_SCALE_INC = 6;
    private static final int BTN_WIN_DEC   = 7;
    private static final int BTN_WIN_INC   = 8;
    private static final int BTN_MODE      = 9;
    private static final int BTN_VL        = 12;
    private static final int BTN_COLORS    = 10;
    private static final int BTN_DONE      = 11;

    private GuiButton anchorBtn;
    private GuiButton modeBtn;
    private GuiButton vlBtn;

    public DpsConfigScreen(GuiScreen parent) {
        this.parent = parent;
        this.cfg = DpsMeter.config;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int cx = width / 2;
        int baseY = height / 2 - 104;
        int bw = 20;
        int fw = 160;

        anchorBtn = new GuiButton(BTN_ANCHOR, cx - fw / 2, baseY, fw, 20, "Anchor: " + cfg.anchor.getDisplayName());
        buttonList.add(anchorBtn);

        int row = baseY + 28;
        buttonList.add(new GuiButton(BTN_X_DEC,     cx - fw/2 - bw - 2, row, bw, 20, "<"));
        buttonList.add(new GuiButton(BTN_X_INC,     cx + fw/2 + 2,      row, bw, 20, ">"));

        row += 26;
        buttonList.add(new GuiButton(BTN_Y_DEC,     cx - fw/2 - bw - 2, row, bw, 20, "<"));
        buttonList.add(new GuiButton(BTN_Y_INC,     cx + fw/2 + 2,      row, bw, 20, ">"));

        row += 26;
        buttonList.add(new GuiButton(BTN_SCALE_DEC, cx - fw/2 - bw - 2, row, bw, 20, "<"));
        buttonList.add(new GuiButton(BTN_SCALE_INC, cx + fw/2 + 2,      row, bw, 20, ">"));

        row += 26;
        buttonList.add(new GuiButton(BTN_WIN_DEC,   cx - fw/2 - bw - 2, row, bw, 20, "<"));
        buttonList.add(new GuiButton(BTN_WIN_INC,   cx + fw/2 + 2,      row, bw, 20, ">"));

        row += 28;
        modeBtn = new GuiButton(BTN_MODE, cx - fw / 2, row, fw, 20, modeLabel(cfg.dpsMode));
        buttonList.add(modeBtn);

        row += 28;
        vlBtn = new GuiButton(BTN_VL, cx - fw / 2, row, fw, 20, vlLabel(cfg.vlMode));
        buttonList.add(vlBtn);

        row += 28;
        buttonList.add(new GuiButton(BTN_COLORS, cx - 50, row, 100, 20, "Colors..."));

        row += 28;
        buttonList.add(new GuiButton(BTN_DONE, cx - 50, row, 100, 20, "Done"));
    }

    private static String modeLabel(DpsConfig.DpsMode mode) {
        switch (mode) {
            case TEAM:   return "Mode: Team [T]";
            case SOLO:   return "Mode: Solo [S]";
            default:     return "Mode: On Hit [H]";
        }
    }

    private static String vlLabel(boolean vl) {
        return vl ? "VL Mode: ON" : "VL Mode: OFF";
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case BTN_ANCHOR:
                int next = (cfg.anchor.ordinal() + 1) % Anchor.values().length;
                cfg.anchor = Anchor.values()[next];
                anchorBtn.displayString = "Anchor: " + cfg.anchor.getDisplayName();
                break;
            case BTN_X_DEC:   cfg.x = Math.max(-2000, cfg.x - 10); break;
            case BTN_X_INC:   cfg.x = Math.min(4000,  cfg.x + 10); break;
            case BTN_Y_DEC:   cfg.y = Math.max(-2000, cfg.y - 10); break;
            case BTN_Y_INC:   cfg.y = Math.min(4000,  cfg.y + 10); break;
            case BTN_SCALE_DEC: cfg.scale = Math.max(0.25f, cfg.scale - 0.25f); break;
            case BTN_SCALE_INC: cfg.scale = Math.min(8.0f,  cfg.scale + 0.25f); break;
            case BTN_WIN_DEC: cfg.windowSeconds = Math.max(1,  cfg.windowSeconds - 1); break;
            case BTN_WIN_INC: cfg.windowSeconds = Math.min(60, cfg.windowSeconds + 1); break;
            case BTN_MODE:
                DpsConfig.DpsMode[] modes = DpsConfig.DpsMode.values();
                cfg.dpsMode = modes[(cfg.dpsMode.ordinal() + 1) % modes.length];
                modeBtn.displayString = modeLabel(cfg.dpsMode);
                break;
            case BTN_VL:
                cfg.vlMode = !cfg.vlMode;
                vlBtn.displayString = vlLabel(cfg.vlMode);
                break;
            case BTN_COLORS:
                cfg.save();
                mc.displayGuiScreen(new DpsColorScreen(this));
                break;
            case BTN_DONE:
                close();
                break;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);

        int cx = width / 2;
        int baseY = height / 2 - 104;

        drawCenteredString(fontRenderer, "DPS Meter Settings", cx, baseY - 18, 0xFFFFFF);

        int row = baseY + 28;
        drawCenteredString(fontRenderer, "X Offset: " + cfg.x, cx, row + 5, 0xAAAAAA);
        row += 26;
        drawCenteredString(fontRenderer, "Y Offset: " + cfg.y, cx, row + 5, 0xAAAAAA);
        row += 26;
        drawCenteredString(fontRenderer, "Scale: " + String.format("%.2f", cfg.scale), cx, row + 5, 0xAAAAAA);
        row += 26;
        drawCenteredString(fontRenderer, "Window: " + cfg.windowSeconds + "s", cx, row + 5, 0xAAAAAA);

        DpsHudRenderer.render(new net.minecraft.client.gui.ScaledResolution(mc));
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
