package com.example.dpsmeter;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.Loader;

import java.io.File;

public class DpsConfig {

    private static Configuration forgeConfig;

    public enum DpsMode { TEAM, SOLO, ON_HIT }

    public int x = 10;
    public int y = 10;
    public float scale = 1.5f;
    public int windowSeconds = 5;
    public Anchor anchor = Anchor.TOP_LEFT;
    public DpsMode dpsMode = DpsMode.SOLO;
    public boolean vlMode = false;
    public int bgColor = 0x80000000;
    public int activeColor = 0xFF55FF55;
    public int inactiveColor = 0xFFAAAAAA;

    public static DpsConfig load() {
        File configFile = new File(Loader.instance().getConfigDir(), "dps_meter.cfg");
        forgeConfig = new Configuration(configFile);
        forgeConfig.load();

        DpsConfig cfg = new DpsConfig();
        cfg.x             = forgeConfig.getInt("x", "display", 10, -2000, 4000, "X pixel offset from anchor");
        cfg.y             = forgeConfig.getInt("y", "display", 10, -2000, 4000, "Y pixel offset from anchor");
        cfg.scale         = forgeConfig.getFloat("scale", "display", 1.5f, 0.25f, 8.0f, "HUD element scale");
        cfg.windowSeconds = forgeConfig.getInt("windowSeconds", "display", 5, 1, 60, "DPS averaging window in seconds");
        String modeStr    = forgeConfig.getString("dpsMode", "display", "SOLO", "Damage mode: TEAM, SOLO, ON_HIT");
        try { cfg.dpsMode = DpsMode.valueOf(modeStr); } catch (Exception e) { cfg.dpsMode = DpsMode.SOLO; }
        cfg.vlMode        = forgeConfig.getBoolean("vlMode", "display", false, "VL damage filter mode");
        String anchorStr  = forgeConfig.getString("anchor", "display", "TOP_LEFT",
                "Anchor: TOP_LEFT, TOP_CENTER, TOP_RIGHT, CENTER_LEFT, CENTER, CENTER_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT");
        try { cfg.anchor = Anchor.valueOf(anchorStr); } catch (Exception e) { cfg.anchor = Anchor.TOP_LEFT; }
        cfg.bgColor       = parseHex(forgeConfig.getString("bgColor",       "colors", "80000000", "Background ARGB color (hex AARRGGBB)"), 0x80000000);
        cfg.activeColor   = parseHex(forgeConfig.getString("activeColor",   "colors", "FF55FF55", "Active text ARGB color (hex AARRGGBB)"), 0xFF55FF55);
        cfg.inactiveColor = parseHex(forgeConfig.getString("inactiveColor", "colors", "FFAAAAAA", "Inactive text ARGB color (hex AARRGGBB)"), 0xFFAAAAAA);

        if (forgeConfig.hasChanged()) forgeConfig.save();
        return cfg;
    }

    private static int parseHex(String s, int fallback) {
        try { return (int) Long.parseLong(s.trim(), 16); } catch (Exception e) { return fallback; }
    }

    public void save() {
        if (forgeConfig == null) return;
        forgeConfig.get("display", "x", 10).set(x);
        forgeConfig.get("display", "y", 10).set(y);
        forgeConfig.get("display", "scale", 1.5f).set(scale);
        forgeConfig.get("display", "windowSeconds", 5).set(windowSeconds);
        forgeConfig.get("display", "dpsMode", "SOLO").set(dpsMode.name());
        forgeConfig.get("display", "vlMode", false).set(vlMode);
        forgeConfig.get("display", "anchor", "TOP_LEFT").set(anchor.name());
        forgeConfig.get("colors", "bgColor",       "80000000").set(String.format("%08X", bgColor));
        forgeConfig.get("colors", "activeColor",   "FF55FF55").set(String.format("%08X", activeColor));
        forgeConfig.get("colors", "inactiveColor", "FFAAAAAA").set(String.format("%08X", inactiveColor));
        forgeConfig.save();
    }
}
