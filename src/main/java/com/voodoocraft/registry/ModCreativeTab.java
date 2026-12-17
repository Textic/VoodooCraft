package com.voodoocraft.registry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
//? if fabric && >=26.1 {
import com.voodoocraft.util.IdUtil;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else if fabric {
/*import com.voodoocraft.util.IdUtil;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
*///?}
//? if neoforge {
/*import com.voodoocraft.VoodooCraft;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

public final class ModCreativeTab {
    private ModCreativeTab() {
    }

    private static CreativeModeTab.Builder createTabBuilder() {
        //? if fabric && >=26.1 {
        return FabricCreativeModeTab.builder();
        //?} else if fabric {
        /*return FabricItemGroup.builder();
        *///?} else {
        /*return CreativeModeTab.builder();
        *///?}
    }

    private static CreativeModeTab buildMainTab() {
        return createTabBuilder()
                .title(Component.translatable("itemGroup.voodoocraft.main"))
                .icon(() -> new ItemStack(ModItems.abyssalVoodooDoll()))
                .displayItems((parameters, output) -> {
                    output.accept(ModItems.voodooGrimoire());
                    output.accept(ModItems.voodooAltar());
                    output.accept(ModItems.wardTable());
                    output.accept(ModItems.taglockNeedle());
                    output.accept(ModItems.rawStrawEffigy());
                    output.accept(ModItems.strawVoodooDoll());
                    output.accept(ModItems.rawSoulEffigy());
                    output.accept(ModItems.soulVoodooDoll());
                    output.accept(ModItems.rawAbyssalEffigy());
                    output.accept(ModItems.abyssalVoodooDoll());
                    output.accept(ModItems.voodooPin());
                    output.accept(ModItems.voodooWard());
                })
                .build();
    }

    //? if fabric {
    private static CreativeModeTab mainTab;

    public static void register() {
        mainTab = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                IdUtil.of("main"),
                buildMainTab()
        );
    }

    public static CreativeModeTab mainTab() {
        return mainTab;
    }
    //?} else {
    /*public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, VoodooCraft.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_TABS.register("main", ModCreativeTab::buildMainTab);

    public static void register(IEventBus modBus) {
        CREATIVE_TABS.register(modBus);
    }

    public static CreativeModeTab mainTab() {
        return MAIN_TAB.get();
    }
    *///?}
}
