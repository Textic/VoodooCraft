package com.voodoocraft.menu;

import com.voodoocraft.registry.ModMenus;
import com.voodoocraft.ritual.PossessionManager;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Custom player-inventory-style container menu for Puppet Possession.
 * Exposes ONLY the possessed victim's real inventory (4 armor slots, 1 offhand slot,
 * working 2x2 crafting grid + output, 3x9 main inventory, and 1x9 hotbar) with ZERO
 * slots from the controlling caster's own body.
 */
public final class PuppetInventoryMenu extends AbstractContainerMenu {

    public static final int RESULT_SLOT = 0;
    public static final int CRAFT_START = 1;
    public static final int CRAFT_END = 5;     // exclusive (slots 1..4)
    public static final int ARMOR_START = 5;
    public static final int ARMOR_END = 9;     // exclusive (slots 5..8)
    public static final int OFFHAND_SLOT = 9;
    public static final int MAIN_START = 10;
    public static final int MAIN_END = 37;     // exclusive (slots 10..36)
    public static final int HOTBAR_START = 37;
    public static final int HOTBAR_END = 46;   // exclusive (slots 37..45)

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final Container victimContainer;
    private final CraftingContainer craftSlots = new TransientCraftingContainer(this, 2, 2);
    private final ResultContainer resultSlots = new ResultContainer();
    private final ContainerData syncedData;
    private final Player caster;
    @Nullable
    private final ServerPlayer victim;

    /** Client-side factory constructor used by {@link ModMenus}. */
    public PuppetInventoryMenu(int syncId, Inventory casterInv) {
        this(syncId, casterInv.player, new SimpleContainer(41), new SimpleContainerData(2), null);
    }

    /** Server-side constructor backed directly by the possessed victim's live inventory. */
    public PuppetInventoryMenu(
            int syncId,
            Player caster,
            Container victimContainer,
            ContainerData syncedData,
            @Nullable ServerPlayer victim
    ) {
        super(ModMenus.puppetInventory(), syncId);
        this.caster = caster;
        this.victimContainer = victimContainer;
        this.syncedData = syncedData;
        this.victim = victim;
        addDataSlots(this.syncedData);

        // Slot 0: 2x2 Crafting Output (GUI D pixel box at 156, 44 -> inner 157, 45)
        this.addSlot(new ResultSlot(caster, this.craftSlots, this.resultSlots, 0, 157, 45));

        // Slots 1..4: 2x2 Personal Crafting Grid (GUI D boxes at 104/122, 35/53 -> inner 105/123, 36/54)
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                this.addSlot(createSlot(
                        this.craftSlots,
                        col + row * 2,
                        105 + col * 18,
                        36 + row * 18,
                        SlotKind.CRAFT
                ));
            }
        }

        // Slots 5..8: Victim's 4 Armor Slots (HEAD..FEET, container indices 36..39, GUI D x=13, y=26/44/62/80)
        for (int i = 0; i < 4; i++) {
            EquipmentSlot equipSlot = ARMOR_SLOTS[i];
            this.addSlot(createArmorSlot(victimContainer, 36 + i, 13, 26 + i * 18, equipSlot));
        }

        // Slot 9: Victim's Offhand Slot (container index 40, GUI D box 86,79 -> inner 87,80)
        this.addSlot(createSlot(victimContainer, 40, 87, 80, SlotKind.EQUIPMENT));

        // Slots 10..36: Victim's 3x9 Main Inventory (container indices 0..26, GUI D x=13..157, y=104..140)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(createSlot(
                        victimContainer,
                        col + row * 9,
                        13 + col * 18,
                        104 + row * 18,
                        SlotKind.INVENTORY
                ));
            }
        }

        // Slots 37..45: Victim's 1x9 Hotbar (container indices 27..35, GUI D x=13..157, y=163)
        for (int col = 0; col < 9; col++) {
            this.addSlot(createSlot(
                    victimContainer,
                    27 + col,
                    13 + col * 18,
                    163,
                    SlotKind.HOTBAR
            ));
        }
    }

    private enum SlotKind {
        CRAFT,
        EQUIPMENT,
        INVENTORY,
        HOTBAR
    }

    private static Slot createSlot(Container container, int index, int x, int y, SlotKind kind) {
        //? if >=26.4 {
        Slot.Section section = switch (kind) {
            case CRAFT -> Slot.Section.INPUT;
            case EQUIPMENT -> Slot.Section.EQUIPMENT;
            case INVENTORY -> Slot.Section.INVENTORY;
            case HOTBAR -> Slot.Section.HOTBAR;
        };
        return new Slot(container, index, x, y, section);
        //?} else {
        /*return new Slot(container, index, x, y);
        *///?}
    }

    private Slot createArmorSlot(Container container, int index, int x, int y, EquipmentSlot equipSlot) {
        Player equipChecker = this.victim != null ? this.victim : this.caster;
        //? if >=26.4 {
        return new Slot(container, index, x, y, Slot.Section.EQUIPMENT) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return equipSlot == equipChecker.getEquipmentSlotForItem(stack);
            }
        };
        //?} else {
        /*return new Slot(container, index, x, y) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return equipSlot == equipChecker.getEquipmentSlotForItem(stack);
            }
        };
        *///?}
    }

    public int getVictimEntityId() {
        return this.syncedData.get(0);
    }

    public int getRemainingSeconds() {
        return this.syncedData.get(1);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.craftSlots && this.caster instanceof ServerPlayer serverCaster
                && serverCaster.level() instanceof ServerLevel serverLevel) {
            updateCraftingResult(serverLevel, serverCaster);
        }
    }

    private void updateCraftingResult(ServerLevel serverLevel, ServerPlayer serverCaster) {
        CraftingInput craftInput = this.craftSlots.asCraftInput();
        ItemStack result = ItemStack.EMPTY;
        Optional<RecipeHolder<CraftingRecipe>> optional = serverLevel.getServer()
                .getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, craftInput, serverLevel);
        if (optional.isPresent()) {
            RecipeHolder<CraftingRecipe> holder = optional.get();
            CraftingRecipe recipe = holder.value();
            //? if >=1.21.11 {
            if (this.resultSlots.setRecipeUsed(serverCaster, holder)) {
            //?} else {
            /*if (this.resultSlots.setRecipeUsed(serverLevel, serverCaster, holder)) {
            *///?}
                //? if >=26.1 {
                ItemStack assembled = recipe.assemble(craftInput);
                //?} else {
                /*ItemStack assembled = recipe.assemble(craftInput, serverLevel.registryAccess());
                *///?}
                if (assembled.isItemEnabled(serverLevel.enabledFeatures())) {
                    result = assembled;
                }
            }
        }
        this.resultSlots.setItem(0, result);
        this.setRemoteSlot(RESULT_SLOT, result);
        if (serverCaster.connection != null) {
            serverCaster.connection.send(new ClientboundContainerSetSlotPacket(
                    this.containerId,
                    this.incrementStateId(),
                    RESULT_SLOT,
                    result
            ));
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.resultSlots && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.victimContainer.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        if (!player.level().isClientSide() && player instanceof ServerPlayer serverCaster) {
            // Return any item held on cursor back to the VICTIM (never into the caster's inventory!)
            ItemStack carried = this.getCarried();
            if (!carried.isEmpty()) {
                this.setCarried(ItemStack.EMPTY);
                returnStackToVictim(serverCaster, carried);
            }
            // Return any items left in the 2x2 crafting grid to the VICTIM's inventory
            for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
                ItemStack leftover = this.craftSlots.removeItemNoUpdate(i);
                if (!leftover.isEmpty()) {
                    returnStackToVictim(serverCaster, leftover);
                }
            }
            if (this.victim != null && this.victim.isAlive() && !this.victim.isRemoved()) {
                this.victim.getInventory().setChanged();
                this.victim.inventoryMenu.broadcastChanges();
                if (PossessionManager.isPossessing(serverCaster.getUUID(), this.victim.getUUID())) {
                    PossessionManager.syncVictimHotbar(serverCaster, this.victim);
                }
            }
        }
        this.resultSlots.clearContent();
        super.removed(player);
    }

    private void returnStackToVictim(ServerPlayer serverCaster, ItemStack stack) {
        if (this.victim != null && this.victim.isAlive() && !this.victim.isRemoved()) {
            if (!this.victim.getInventory().add(stack) && !stack.isEmpty()) {
                PossessionManager.dropItemAtVictim(serverCaster, stack);
            }
        } else {
            PossessionManager.dropItemAtVictim(serverCaster, stack);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack current = slot.getItem();
            copy = current.copy();
            Player equipChecker = this.victim != null ? this.victim : player;
            EquipmentSlot equipSlot = equipChecker.getEquipmentSlotForItem(copy);

            if (index == RESULT_SLOT) {
                if (!this.moveItemStackTo(current, MAIN_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(current, copy);
            } else if (index >= CRAFT_START && index < CRAFT_END) {
                if (!this.moveItemStackTo(current, MAIN_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= ARMOR_START && index < ARMOR_END) {
                if (!this.moveItemStackTo(current, MAIN_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index == OFFHAND_SLOT) {
                if (!this.moveItemStackTo(current, MAIN_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (equipSlot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                    && !this.slots.get(ARMOR_START + armorIndexFor(equipSlot)).hasItem()) {
                int targetArmorSlot = ARMOR_START + armorIndexFor(equipSlot);
                if (!this.moveItemStackTo(current, targetArmorSlot, targetArmorSlot + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (copy.is(Items.SHIELD) && !this.slots.get(OFFHAND_SLOT).hasItem()) {
                if (!this.moveItemStackTo(current, OFFHAND_SLOT, OFFHAND_SLOT + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= MAIN_START && index < MAIN_END) {
                if (!this.moveItemStackTo(current, HOTBAR_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= HOTBAR_START && index < HOTBAR_END) {
                if (!this.moveItemStackTo(current, MAIN_START, MAIN_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(current, MAIN_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }

            if (current.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY, copy);
            } else {
                slot.setChanged();
            }
            if (current.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, current);
            if (index == RESULT_SLOT && !current.isEmpty() && player instanceof ServerPlayer serverCaster) {
                PossessionManager.dropItemAtVictim(serverCaster, current);
            }
        }
        return copy;
    }

    private static int armorIndexFor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            case FEET -> 3;
            default -> 0;
        };
    }
}
