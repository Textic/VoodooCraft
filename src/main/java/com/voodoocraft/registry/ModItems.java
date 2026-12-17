package com.voodoocraft.registry;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.item.RawEffigyItem;
import com.voodoocraft.item.TaglockNeedleItem;
import com.voodoocraft.item.VoodooDollItem;
import com.voodoocraft.item.VoodooGrimoireItem;
import com.voodoocraft.item.VoodooPinItem;
import com.voodoocraft.item.VoodooWardItem;
import com.voodoocraft.util.IdUtil;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
//? if >=1.21.2 {
import net.minecraft.resources.ResourceKey;
//?}
//? if fabric {
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

public final class ModItems {
    private ModItems() {
    }

    private static Item.Properties itemProperties(String id) {
        Item.Properties props = new Item.Properties();
        //? if >=1.21.2 {
        props = props.setId(ResourceKey.create(Registries.ITEM, IdUtil.of(id)));
        //?}
        return props;
    }

    private static Item.Properties blockItemProperties(String id) {
        Item.Properties props = itemProperties(id);
        //? if >=1.21.2 {
        props = props.useBlockDescriptionPrefix();
        //?}
        return props;
    }

    private static BlockItem createVoodooAltarItem() {
        return new BlockItem(ModBlocks.voodooAltar(), blockItemProperties("voodoo_altar"));
    }

    private static BlockItem createWardTableItem() {
        return new BlockItem(ModBlocks.wardTable(), blockItemProperties("ward_table"));
    }

    private static RawEffigyItem createRawEffigyItem(String id, VoodooTier tier) {
        return new RawEffigyItem(tier, itemProperties(id));
    }

    private static VoodooDollItem createVoodooDollItem(String id, VoodooTier tier, boolean fireResistant) {
        Item.Properties props = itemProperties(id)
                .stacksTo(1)
                .durability(Math.max(1, tier.settings().durability));
        if (fireResistant) {
            props = props.fireResistant();
        }
        return new VoodooDollItem(tier, props);
    }

    private static TaglockNeedleItem createTaglockNeedleItem() {
        return new TaglockNeedleItem(itemProperties("taglock_needle").stacksTo(1));
    }

    private static VoodooPinItem createVoodooPinItem() {
        return new VoodooPinItem(itemProperties("voodoo_pin").durability(64));
    }

    private static VoodooWardItem createVoodooWardItem() {
        int charges = Math.max(1, VoodooCraft.getConfig().voodooWardCharges);
        return new VoodooWardItem(itemProperties("voodoo_ward").stacksTo(1).durability(charges));
    }

    private static VoodooGrimoireItem createVoodooGrimoireItem() {
        return new VoodooGrimoireItem(itemProperties("voodoo_grimoire").stacksTo(1));
    }

    //? if fabric {
    private static BlockItem voodooAltar;
    private static BlockItem wardTable;
    private static RawEffigyItem rawStrawEffigy;
    private static RawEffigyItem rawSoulEffigy;
    private static RawEffigyItem rawAbyssalEffigy;
    private static VoodooDollItem strawVoodooDoll;
    private static VoodooDollItem soulVoodooDoll;
    private static VoodooDollItem abyssalVoodooDoll;
    private static TaglockNeedleItem taglockNeedle;
    private static VoodooPinItem voodooPin;
    private static VoodooWardItem voodooWard;
    private static VoodooGrimoireItem voodooGrimoire;

    private static <T extends Item> T registerItem(String id, T item) {
        return Registry.register(BuiltInRegistries.ITEM, IdUtil.of(id), item);
    }

    public static void register() {
        voodooAltar = registerItem("voodoo_altar", createVoodooAltarItem());
        wardTable = registerItem("ward_table", createWardTableItem());
        rawStrawEffigy = registerItem("raw_straw_effigy", createRawEffigyItem("raw_straw_effigy", VoodooTier.STRAW));
        rawSoulEffigy = registerItem("raw_soul_effigy", createRawEffigyItem("raw_soul_effigy", VoodooTier.SOUL));
        rawAbyssalEffigy = registerItem("raw_abyssal_effigy", createRawEffigyItem("raw_abyssal_effigy", VoodooTier.ABYSSAL));
        strawVoodooDoll = registerItem("straw_voodoo_doll", createVoodooDollItem("straw_voodoo_doll", VoodooTier.STRAW, false));
        soulVoodooDoll = registerItem("soul_voodoo_doll", createVoodooDollItem("soul_voodoo_doll", VoodooTier.SOUL, false));
        abyssalVoodooDoll = registerItem("abyssal_voodoo_doll", createVoodooDollItem("abyssal_voodoo_doll", VoodooTier.ABYSSAL, true));
        taglockNeedle = registerItem("taglock_needle", createTaglockNeedleItem());
        voodooPin = registerItem("voodoo_pin", createVoodooPinItem());
        voodooWard = registerItem("voodoo_ward", createVoodooWardItem());
        voodooGrimoire = registerItem("voodoo_grimoire", createVoodooGrimoireItem());
    }

    public static BlockItem voodooAltar() {
        return voodooAltar;
    }

    public static BlockItem wardTable() {
        return wardTable;
    }

    public static RawEffigyItem rawStrawEffigy() {
        return rawStrawEffigy;
    }

    public static RawEffigyItem rawSoulEffigy() {
        return rawSoulEffigy;
    }

    public static RawEffigyItem rawAbyssalEffigy() {
        return rawAbyssalEffigy;
    }

    public static VoodooDollItem strawVoodooDoll() {
        return strawVoodooDoll;
    }

    public static VoodooDollItem soulVoodooDoll() {
        return soulVoodooDoll;
    }

    public static VoodooDollItem abyssalVoodooDoll() {
        return abyssalVoodooDoll;
    }

    public static TaglockNeedleItem taglockNeedle() {
        return taglockNeedle;
    }

    public static VoodooPinItem voodooPin() {
        return voodooPin;
    }

    public static VoodooWardItem voodooWard() {
        return voodooWard;
    }

    public static VoodooGrimoireItem voodooGrimoire() {
        return voodooGrimoire;
    }
    //?} else {
    /*public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, VoodooCraft.MOD_ID);

    public static final DeferredHolder<Item, BlockItem> VOODOO_ALTAR =
            ITEMS.register("voodoo_altar", ModItems::createVoodooAltarItem);
    public static final DeferredHolder<Item, BlockItem> WARD_TABLE =
            ITEMS.register("ward_table", ModItems::createWardTableItem);
    public static final DeferredHolder<Item, RawEffigyItem> RAW_STRAW_EFFIGY =
            ITEMS.register("raw_straw_effigy", () -> createRawEffigyItem("raw_straw_effigy", VoodooTier.STRAW));
    public static final DeferredHolder<Item, RawEffigyItem> RAW_SOUL_EFFIGY =
            ITEMS.register("raw_soul_effigy", () -> createRawEffigyItem("raw_soul_effigy", VoodooTier.SOUL));
    public static final DeferredHolder<Item, RawEffigyItem> RAW_ABYSSAL_EFFIGY =
            ITEMS.register("raw_abyssal_effigy", () -> createRawEffigyItem("raw_abyssal_effigy", VoodooTier.ABYSSAL));
    public static final DeferredHolder<Item, VoodooDollItem> STRAW_VOODOO_DOLL =
            ITEMS.register("straw_voodoo_doll", () -> createVoodooDollItem("straw_voodoo_doll", VoodooTier.STRAW, false));
    public static final DeferredHolder<Item, VoodooDollItem> SOUL_VOODOO_DOLL =
            ITEMS.register("soul_voodoo_doll", () -> createVoodooDollItem("soul_voodoo_doll", VoodooTier.SOUL, false));
    public static final DeferredHolder<Item, VoodooDollItem> ABYSSAL_VOODOO_DOLL =
            ITEMS.register("abyssal_voodoo_doll", () -> createVoodooDollItem("abyssal_voodoo_doll", VoodooTier.ABYSSAL, true));
    public static final DeferredHolder<Item, TaglockNeedleItem> TAGLOCK_NEEDLE =
            ITEMS.register("taglock_needle", ModItems::createTaglockNeedleItem);
    public static final DeferredHolder<Item, VoodooPinItem> VOODOO_PIN =
            ITEMS.register("voodoo_pin", ModItems::createVoodooPinItem);
    public static final DeferredHolder<Item, VoodooWardItem> VOODOO_WARD =
            ITEMS.register("voodoo_ward", ModItems::createVoodooWardItem);
    public static final DeferredHolder<Item, VoodooGrimoireItem> VOODOO_GRIMOIRE =
            ITEMS.register("voodoo_grimoire", ModItems::createVoodooGrimoireItem);

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    public static BlockItem voodooAltar() {
        return VOODOO_ALTAR.get();
    }

    public static BlockItem wardTable() {
        return WARD_TABLE.get();
    }

    public static RawEffigyItem rawStrawEffigy() {
        return RAW_STRAW_EFFIGY.get();
    }

    public static RawEffigyItem rawSoulEffigy() {
        return RAW_SOUL_EFFIGY.get();
    }

    public static RawEffigyItem rawAbyssalEffigy() {
        return RAW_ABYSSAL_EFFIGY.get();
    }

    public static VoodooDollItem strawVoodooDoll() {
        return STRAW_VOODOO_DOLL.get();
    }

    public static VoodooDollItem soulVoodooDoll() {
        return SOUL_VOODOO_DOLL.get();
    }

    public static VoodooDollItem abyssalVoodooDoll() {
        return ABYSSAL_VOODOO_DOLL.get();
    }

    public static TaglockNeedleItem taglockNeedle() {
        return TAGLOCK_NEEDLE.get();
    }

    public static VoodooPinItem voodooPin() {
        return VOODOO_PIN.get();
    }

    public static VoodooWardItem voodooWard() {
        return VOODOO_WARD.get();
    }

    public static VoodooGrimoireItem voodooGrimoire() {
        return VOODOO_GRIMOIRE.get();
    }
    *///?}

    public static VoodooDollItem dollForTier(VoodooTier tier) {
        Objects.requireNonNull(tier, "tier");
        return switch (tier) {
            case STRAW -> strawVoodooDoll();
            case SOUL -> soulVoodooDoll();
            case ABYSSAL -> abyssalVoodooDoll();
        };
    }

    public static RawEffigyItem rawEffigyForTier(VoodooTier tier) {
        Objects.requireNonNull(tier, "tier");
        return switch (tier) {
            case STRAW -> rawStrawEffigy();
            case SOUL -> rawSoulEffigy();
            case ABYSSAL -> rawAbyssalEffigy();
        };
    }
}
