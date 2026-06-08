package com.example.dpsmeter;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

@Mod(modid = DpsMeter.MOD_ID, name = "DPS Meter", version = "1.0.0", clientSideOnly = true,
        guiFactory = "com.example.dpsmeter.DpsGuiFactory")
public class DpsMeter {

    public static final String MOD_ID = "dps_meter";
    public static DpsConfig config;
    public static DpsTracker tracker;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        config = DpsConfig.load();
        tracker = new DpsTracker();
        MinecraftForge.EVENT_BUS.register(new EventHandler());
    }
}
