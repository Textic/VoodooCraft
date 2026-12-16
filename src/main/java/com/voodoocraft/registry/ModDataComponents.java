package com.voodoocraft.registry;

import com.voodoocraft.core.BoundTarget;
import net.minecraft.core.component.DataComponentType;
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

    public static void register() {
        boundTarget = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                IdUtil.of("bound_target"),
                DataComponentType.<BoundTarget>builder()
                        .persistent(BoundTarget.CODEC)
                        .networkSynchronized(BoundTarget.STREAM_CODEC)
                        .build()
        );
    }

    public static DataComponentType<BoundTarget> boundTarget() {
        return boundTarget;
    }
    //?} else {
    /*public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, VoodooCraft.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BoundTarget>> BOUND_TARGET =
            DATA_COMPONENTS.registerComponentType("bound_target", builder -> builder
                    .persistent(BoundTarget.CODEC)
                    .networkSynchronized(BoundTarget.STREAM_CODEC));

    public static void register(IEventBus modBus) {
        DATA_COMPONENTS.register(modBus);
    }

    public static DataComponentType<BoundTarget> boundTarget() {
        return BOUND_TARGET.get();
    }
    *///?}
}
