//? if fabric {
package com.voodoocraft.fabric;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModBlocks;
import com.voodoocraft.registry.ModCreativeTab;
import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.registry.ModMenus;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class VoodooCraftFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        VoodooCraft.loadConfig(FabricLoader.getInstance().getConfigDir());
        ModDataComponents.register();
        ModBlocks.register();
        ModBlockEntities.register();
        ModItems.register();
        ModMenus.register();
        ModCreativeTab.register();
        ModNetworking.registerPayloads();
        VoodooCraft.initCommon();
    }
}
//?}
