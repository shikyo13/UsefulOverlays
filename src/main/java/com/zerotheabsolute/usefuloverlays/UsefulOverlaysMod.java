package com.zerotheabsolute.usefuloverlays;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UsefulOverlaysMod implements ModInitializer {
    public static final String MOD_ID = "usefuloverlays";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Useful Overlays Mod initialized");
    }
}