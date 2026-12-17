package com.voodoocraft.registry;

import com.voodoocraft.block.VoodooAltarBlock;
import com.voodoocraft.block.WardTableBlock;
import com.voodoocraft.util.IdUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
//? if >=1.21.2 {
import net.minecraft.resources.ResourceKey;
//?}
//? if fabric {
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import com.voodoocraft.VoodooCraft;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

public final class ModBlocks {
    private ModBlocks() {
    }

    private static BlockBehaviour.Properties createAltarProperties() {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .strength(4.0f, 1200.0f)
                .requiresCorrectToolForDrops()
                .lightLevel(VoodooAltarBlock::getLightLevel)
                .noOcclusion();
        //? if >=1.21.2 {
        props = props.setId(ResourceKey.create(Registries.BLOCK, IdUtil.of("voodoo_altar")));
        //?}
        return props;
    }

    private static BlockBehaviour.Properties createWardTableProperties() {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .strength(3.0f, 600.0f)
                .requiresCorrectToolForDrops()
                .noOcclusion();
        //? if >=1.21.2 {
        props = props.setId(ResourceKey.create(Registries.BLOCK, IdUtil.of("ward_table")));
        //?}
        return props;
    }

    //? if fabric {
    private static VoodooAltarBlock voodooAltar;
    private static WardTableBlock wardTable;

    public static void register() {
        voodooAltar = Registry.register(
                BuiltInRegistries.BLOCK,
                IdUtil.of("voodoo_altar"),
                new VoodooAltarBlock(createAltarProperties())
        );
        wardTable = Registry.register(
                BuiltInRegistries.BLOCK,
                IdUtil.of("ward_table"),
                new WardTableBlock(createWardTableProperties())
        );
    }

    public static VoodooAltarBlock voodooAltar() {
        return voodooAltar;
    }

    public static WardTableBlock wardTable() {
        return wardTable;
    }
    //?} else {
    /*public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, VoodooCraft.MOD_ID);

    public static final DeferredHolder<Block, VoodooAltarBlock> VOODOO_ALTAR =
            BLOCKS.register("voodoo_altar", () -> new VoodooAltarBlock(createAltarProperties()));

    public static final DeferredHolder<Block, WardTableBlock> WARD_TABLE =
            BLOCKS.register("ward_table", () -> new WardTableBlock(createWardTableProperties()));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    public static VoodooAltarBlock voodooAltar() {
        return VOODOO_ALTAR.get();
    }

    public static WardTableBlock wardTable() {
        return WARD_TABLE.get();
    }
    *///?}
}
