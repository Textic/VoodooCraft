package com.voodoocraft.engine;

/**
 * Canonical taxonomy of sympathetic voodoo curses dispatched through {@link VoodooEffectDispatcher}.
 */
public enum VoodooCurseType {
    BURN(1, true),
    LAVA(4, true),
    DROWN(1, true),
    VOID(4, true),
    LAUNCH(1, false),
    STAB(1, false),
    PRICK(1, true),
    FREEZE(1, true),
    ANVIL(2, true),
    EXPLOSION(2, true),
    LIGHTNING(2, true),
    POTION(1, true),
    FALL(2, true),
    PORTAL(4, true),
    SOUL_LINK(12, false),
    POSSESSION(12, false),
    SOUL_SWAP(3, false),
    SUMMON(4, false),
    HEX_TRANSFER(2, false);

    private final int wardChargeCost;
    private final boolean worldHazard;

    VoodooCurseType(int wardChargeCost, boolean worldHazard) {
        this.wardChargeCost = wardChargeCost;
        this.worldHazard = worldHazard;
    }

    /**
     * Number of Voodoo Ward charges consumed to deflect this curse.
     */
    public int wardChargeCost() {
        return this.wardChargeCost;
    }

    /**
     * Whether this curse originates from world environmental interaction on a dropped doll.
     */
    public boolean isWorldHazard() {
        return this.worldHazard;
    }
}
