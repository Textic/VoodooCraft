package com.voodoocraft.item;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if <1.21.11 {
/*import net.minecraft.world.InteractionResultHolder;
import java.util.List;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.11 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Protective poppet that must be bound to a specific Player or Mob to function.
 * Can be bound on a Voodoo Altar (with a filled Taglock Needle or Player Head) or self-bound
 * via Sneak + Right-Click. Protects its bound target from inventory/offhand or any Voodoo Ward Table.
 */
public class VoodooWardItem extends Item {

    public VoodooWardItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static BoundTarget getBoundTarget(ItemStack stack) {
        return stack.get(ModDataComponents.boundTarget());
    }

    public static void setBoundTarget(ItemStack stack, BoundTarget target) {
        syncMaxCharges(stack);
        stack.set(ModDataComponents.boundTarget(), target);
    }

    public static void clearBoundTarget(ItemStack stack) {
        stack.remove(ModDataComponents.boundTarget());
    }

    public static boolean isBound(ItemStack stack) {
        return stack.has(ModDataComponents.boundTarget());
    }

    public static boolean isBoundTo(ItemStack stack, UUID targetUuid) {
        if (targetUuid == null) {
            return false;
        }
        BoundTarget bt = getBoundTarget(stack);
        return bt != null && targetUuid.equals(bt.targetUuid());
    }

    public static int getConfiguredMaxCharges() {
        return Math.max(1, VoodooCraft.getConfig().voodooWardCharges);
    }

    public static void syncMaxDurability(ItemStack stack) {
        syncMaxCharges(stack);
    }

    public static void syncMaxCharges(ItemStack stack) {
        int configured = getConfiguredMaxCharges();
        if (stack.getMaxDamage() != configured) {
            stack.set(DataComponents.MAX_DAMAGE, configured);
            if (stack.getDamageValue() > configured) {
                stack.setDamageValue(configured);
            }
        }
        if (!stack.has(DataComponents.DAMAGE)) {
            stack.set(DataComponents.DAMAGE, 0);
        }
    }

    public static int getRemainingCharges(ItemStack stack) {
        int max = getConfiguredMaxCharges();
        return Math.max(0, max - stack.getDamageValue());
    }

    /**
     * Consumes the requested charge count from the ward stack (overflow-safe for {@code Integer.MAX_VALUE}).
     *
     * @return {@code true} if the ward shattered (0 charges remaining), {@code false} otherwise.
     */
    public static boolean consumeCharges(ItemStack stack, int amount) {
        syncMaxCharges(stack);
        int max = Math.max(1, stack.getMaxDamage());
        int currentDamage = stack.getDamageValue();
        int safeAmount = Math.max(1, amount);
        int remaining = Math.max(0, max - currentDamage);
        if (safeAmount >= remaining) {
            stack.setDamageValue(max);
            stack.shrink(1);
            return true;
        }
        stack.setDamageValue(currentDamage + safeAmount);
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isBound(stack) || super.isFoil(stack);
    }

    private InteractionResult handleUse(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || isBound(stack)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            BoundTarget selfTarget = new BoundTarget(
                    player.getUUID(),
                    player.getName().getString(),
                    true,
                    "minecraft:player",
                    Optional.of(player.getUUID())
            );
            setBoundTarget(stack, selfTarget);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.3f);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    12, 0.35, 0.4, 0.35, 0.04);
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    8, 0.3, 0.35, 0.3, 0.03);
            VoodooEffectDispatcher.sendOverlay(player,
                    Component.translatable("message.voodoocraft.ward.self_bound")
                            .withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.21.11 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return handleUse(level, player, hand);
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = handleUse(level, player, hand);
        if (result == InteractionResult.SUCCESS) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.pass(stack);
    }
    *///?}

    private void buildTooltip(ItemStack stack, Consumer<Component> tooltipAdder) {
        int max = getConfiguredMaxCharges();
        int remaining = Math.max(0, max - stack.getDamageValue());
        BoundTarget target = getBoundTarget(stack);
        if (target != null) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ward.bound_to", target.targetName())
                    .withStyle(ChatFormatting.GREEN));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.charges", remaining, max)
                    .withStyle(ChatFormatting.GOLD));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ward.cleanse_hint")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ward.unbound")
                    .withStyle(ChatFormatting.RED));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ward.bind_hint")
                    .withStyle(ChatFormatting.GRAY));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.charges", remaining, max)
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    //? if >=1.21.11 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        buildTooltip(stack, tooltipAdder);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents,
                                TooltipFlag tooltipFlag) {
        buildTooltip(stack, tooltipComponents::add);
    }
    *///?}
}
