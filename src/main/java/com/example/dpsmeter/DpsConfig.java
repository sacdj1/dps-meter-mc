package com.example.dpsmeter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class DpsConfig {

    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("dps_meter.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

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
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                DpsConfig cfg = GSON.fromJson(reader, DpsConfig.class);
                if (cfg == null) return new DpsConfig();
                if (cfg.dpsMode == null) cfg.dpsMode = DpsMode.SOLO;
                return cfg;
            } catch (IOException e) {
                return new DpsConfig();
            }
        }
        DpsConfig cfg = new DpsConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
