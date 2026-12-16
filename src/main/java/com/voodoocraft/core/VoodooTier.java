package com.voodoocraft.core;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import net.minecraft.ChatFormatting;

public enum VoodooTier {
    STRAW("straw", 1, ChatFormatting.GOLD),
    SOUL("soul", 2, ChatFormatting.AQUA),
    ABYSSAL("abyssal", 3, ChatFormatting.DARK_PURPLE);

    private final String id;
    private final int level;
    private final ChatFormatting color;

    VoodooTier(String id, int level, ChatFormatting color) {
        this.id = id;
        this.level = level;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    public int level() {
        return this.level;
    }

    public String translationKey() {
        return "tooltip.voodoocraft.tier." + this.id;
    }

    public ChatFormatting color() {
        return this.color;
    }

    public VoodooConfig.TierSettings settings() {
        return VoodooCraft.getConfig().forTier(this);
    }
}
