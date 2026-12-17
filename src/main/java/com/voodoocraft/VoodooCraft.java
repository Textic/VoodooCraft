package com.voodoocraft;

import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.ritual.PossessionManager;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VoodooCraft {
    public static final String MOD_ID = "voodoocraft";
    public static final Logger LOGGER = LoggerFactory.getLogger("VoodooCraft");

    private static volatile VoodooConfig config;

    private VoodooCraft() {
    }

    public static VoodooConfig getConfig() {
        VoodooConfig current = config;
        if (current == null) {
            current = VoodooConfig.defaults();
            config = current;
        }
        return current;
    }

    public static void loadConfig(Path configDir) {
        config = VoodooConfig.loadOrCreate(configDir);
    }

    public static void initCommon() {
        getConfig();
        ModNetworking.setServerPuppetControlHandler(PossessionManager::handleControlInput);

        //? if fabric {
        String loader = "Fabric";
        //?} else {
        /*String loader = "NeoForge";
        *///?}

        //? if >=26.1 {
        String generation = "26.x";
        //?} else {
        /*String generation = "1.21.x";
        *///?}

        LOGGER.info("Initialized VoodooCraft on {} ({})", loader, generation);
    }
}
