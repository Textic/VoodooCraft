package com.voodoocraft.registry;

import com.mojang.serialization.Codec;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
//? if fabric {
import com.voodoocraft.util.IdUtil;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import com.voodoocraft.VoodooCraft;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?}

public final class ModDataComponents {
    private ModDataComponents() {
    }

    //? if fabric {
    private static DataComponentType<BoundTarget> boundTarget;
    private static DataComponentType<Boolean> eternal;
    private static DataComponentType<RitualDollData> ritualDoll;

    public static void register() {
        boundTarget = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                IdUtil.of("bound_target"),
                DataComponentType.<BoundTarget>builder()
                        .persistent(BoundTarget.CODEC)
                        .networkSynchronized(BoundTarget.STREAM_CODEC)
                        .build()
        );
        eternal = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                IdUtil.of("eternal"),
                DataComponentType.<Boolean>builder()
                        .persistent(Codec.BOOL)
                        .networkSynchronized(ByteBufCodecs.BOOL)
                        .build()
        );
        ritualDoll = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                IdUtil.of("ritual_doll"),
                DataComponentType.<RitualDollData>builder()
                        .persistent(RitualDollData.CODEC)
                        .networkSynchronized(RitualDollData.STREAM_CODEC)
                        .build()
        );
    }

    public static DataComponentType<BoundTarget> boundTarget() {
        return boundTarget;
    }

    public static DataComponentType<Boolean> eternal() {
        return eternal;
    }

    public static DataComponentType<RitualDollData> ritualDoll() {
        return ritualDoll;
    }
    //?} else {
    /*public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, VoodooCraft.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BoundTarget>> BOUND_TARGET =
            DATA_COMPONENTS.<BoundTarget>registerComponentType("bound_target", builder -> builder
                    .persistent(BoundTarget.CODEC)
                    .networkSynchronized(BoundTarget.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ETERNAL =
            DATA_COMPONENTS.<Boolean>registerComponentType("eternal", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RitualDollData>> RITUAL_DOLL =
            DATA_COMPONENTS.<RitualDollData>registerComponentType("ritual_doll", builder -> builder
                    .persistent(RitualDollData.CODEC)
                    .networkSynchronized(RitualDollData.STREAM_CODEC));

    public static void register(IEventBus modBus) {
        DATA_COMPONENTS.register(modBus);
    }

    public static DataComponentType<BoundTarget> boundTarget() {
        return BOUND_TARGET.get();
    }

    public static DataComponentType<Boolean> eternal() {
        return ETERNAL.get();
    }

    public static DataComponentType<RitualDollData> ritualDoll() {
        return RITUAL_DOLL.get();
    }
    *///?}
}
