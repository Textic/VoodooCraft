//? if neoforge {
/*package com.voodoocraft.neoforge;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.network.ModNetworking;
import com.voodoocraft.registry.ModBlockEntities;
import com.voodoocraft.registry.ModBlocks;
import com.voodoocraft.registry.ModCreativeTab;
import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.registry.ModItems;
import com.voodoocraft.registry.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

@Mod(VoodooCraft.MOD_ID)
public final class VoodooCraftNeoForge {
    public VoodooCraftNeoForge(IEventBus modBus) {
        VoodooCraft.loadConfig(FMLPaths.CONFIGDIR.get());
        ModDataComponents.register(modBus);
        ModBlocks.register(modBus);
        ModBlockEntities.register(modBus);
        ModItems.register(modBus);
        ModMenus.register(modBus);
        ModCreativeTab.register(modBus);
        ModNetworking.register(modBus);
        VoodooCraft.initCommon();
    }
}
*///?}
