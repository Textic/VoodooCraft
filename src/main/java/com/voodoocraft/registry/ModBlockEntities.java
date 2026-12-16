package com.voodoocraft.registry;

import com.voodoocraft.block.VoodooAltarBlockEntity;
import com.voodoocraft.block.WardTableBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if fabric {
import com.voodoocraft.util.IdUtil;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import com.voodoocraft.VoodooCraft;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

public final class ModBlockEntities {
    private ModBlockEntities() {
    }

    private static BlockEntityType<VoodooAltarBlockEntity> createVoodooAltarType() {
        //? if fabric {
        return FabricBlockEntityTypeBuilder.create(VoodooAltarBlockEntity::new, ModBlocks.voodooAltar()).build();
        //?} else if >=1.21.2 {
        /*return new BlockEntityType<>(VoodooAltarBlockEntity::new, Set.of(ModBlocks.voodooAltar()));
        *///?} else {
        /*return BlockEntityType.Builder.of(VoodooAltarBlockEntity::new, ModBlocks.voodooAltar()).build(null);
        *///?}
    }

    private static BlockEntityType<WardTableBlockEntity> createWardTableType() {
        //? if fabric {
        return FabricBlockEntityTypeBuilder.create(WardTableBlockEntity::new, ModBlocks.wardTable()).build();
        //?} else if >=1.21.2 {
        /*return new BlockEntityType<>(WardTableBlockEntity::new, Set.of(ModBlocks.wardTable()));
        *///?} else {
        /*return BlockEntityType.Builder.of(WardTableBlockEntity::new, ModBlocks.wardTable()).build(null);
        *///?}
    }

    //? if fabric {
    private static BlockEntityType<VoodooAltarBlockEntity> voodooAltar;
    private static BlockEntityType<WardTableBlockEntity> wardTable;

    public static void register() {
        voodooAltar = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                IdUtil.of("voodoo_altar"),
                createVoodooAltarType()
        );
        wardTable = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                IdUtil.of("ward_table"),
                createWardTableType()
        );
    }

    public static BlockEntityType<VoodooAltarBlockEntity> voodooAltar() {
        return voodooAltar;
    }

    public static BlockEntityType<WardTableBlockEntity> wardTable() {
        return wardTable;
    }
    //?} else {
    /*public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, VoodooCraft.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VoodooAltarBlockEntity>> VOODOO_ALTAR =
            BLOCK_ENTITIES.register("voodoo_altar", ModBlockEntities::createVoodooAltarType);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WardTableBlockEntity>> WARD_TABLE =
            BLOCK_ENTITIES.register("ward_table", ModBlockEntities::createWardTableType);

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }

    public static BlockEntityType<VoodooAltarBlockEntity> voodooAltar() {
        return VOODOO_ALTAR.get();
    }

    public static BlockEntityType<WardTableBlockEntity> wardTable() {
        return WARD_TABLE.get();
    }
    *///?}
}
