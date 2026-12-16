package com.voodoocraft.util;

import com.voodoocraft.VoodooCraft;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

public final class IdUtil {
    private IdUtil() {
    }

    //? if >=1.21.11 {
    public static Identifier of(String path) {
        return Identifier.fromNamespaceAndPath(VoodooCraft.MOD_ID, path);
    }

    public static Identifier parse(String id) {
        return Identifier.parse(id);
    }
    //?} else {
    /*public static ResourceLocation of(String path) {
        return ResourceLocation.fromNamespaceAndPath(VoodooCraft.MOD_ID, path);
    }

    public static ResourceLocation parse(String id) {
        return ResourceLocation.parse(id);
    }
    *///?}
}
