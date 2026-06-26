package com.fogmod.fogcoming;

import com.fogmod.fogcoming.common.FogWorldData;
import com.fogmod.fogcoming.events.FogEventHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(FogComingMod.MODID)
public class FogComingMod {

    public static final String MODID = "fogcoming";
    public static final Logger LOGGER = LogManager.getLogger();

    public FogComingMod() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::clientSetup);
        MinecraftForge.EVENT_BUS.register(new FogEventHandler());
        MinecraftForge.EVENT_BUS.register(FogWorldData.class);
    }

    private void setup(final FMLCommonSetupEvent event) {
        LOGGER.info("FogComing Mod initialized - The fog approaches...");
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        LOGGER.info("FogComing client setup complete.");
    }
}
