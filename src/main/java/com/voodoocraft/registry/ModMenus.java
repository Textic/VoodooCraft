package com.voodoocraft.registry;

import com.voodoocraft.menu.PuppetInventoryMenu;
import com.voodoocraft.util.IdUtil;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
//? if fabric {
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import com.voodoocraft.VoodooCraft;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

/**
 * Registers custom VoodooCraft container menu types (including the GUI D Possessed Player Inventory).
 */
public final class ModMenus {
    private ModMenus() {
    }

    private static MenuType<PuppetInventoryMenu> createPuppetInventoryMenuType() {
        return new MenuType<>(PuppetInventoryMenu::new, FeatureFlags.DEFAULT_FLAGS);
    }

    //? if fabric {
    private static MenuType<PuppetInventoryMenu> puppetInventory;

    public static void register() {
        puppetInventory = Registry.register(
                BuiltInRegistries.MENU,
                IdUtil.of("puppet_inventory"),
                createPuppetInventoryMenuType()
        );
    }

    public static MenuType<PuppetInventoryMenu> puppetInventory() {
        return puppetInventory;
    }
    //?} else {
    /*public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, VoodooCraft.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<PuppetInventoryMenu>> PUPPET_INVENTORY =
            MENUS.register("puppet_inventory", ModMenus::createPuppetInventoryMenuType);

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }

    public static MenuType<PuppetInventoryMenu> puppetInventory() {
        return PUPPET_INVENTORY.get();
    }
    *///?}
}
