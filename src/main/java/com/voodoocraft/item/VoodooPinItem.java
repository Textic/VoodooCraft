package com.voodoocraft.item;

import com.voodoocraft.engine.VoodooEffectDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if <1.21.11 {
/*import net.minecraft.world.InteractionResultHolder;
import java.util.List;
*///?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.11 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * Ritual piercing pin. When right-clicked while holding a bound Voodoo Doll in the other hand,
 * drives a sympathetic stab curse straight into the doll's bound target.
 */
public class VoodooPinItem extends Item {

    public VoodooPinItem(Properties properties) {
        super(properties);
    }

    private InteractionResult handleUse(Level level, Player player, InteractionHand hand) {
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack pinStack = player.getItemInHand(hand);
        ItemStack otherStack = player.getItemInHand(otherHand);

        if (!(otherStack.getItem() instanceof VoodooDollItem doll)) {
            return InteractionResult.PASS;
        }

        if (!VoodooDollItem.isCurseActiveDoll(otherStack)) {
            if (!level.isClientSide()) {
                VoodooEffectDispatcher.sendOverlay(player,
                        Component.translatable("message.voodoocraft.curse.unbound")
                                .withStyle(ChatFormatting.GRAY));
            }
            return InteractionResult.FAIL;
        }

        if (VoodooEffectDispatcher.isOnCooldown(player, pinStack)
                || VoodooEffectDispatcher.isOnCooldown(player, otherStack)) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyStab(
                    serverLevel, serverPlayer, otherStack, doll.getTier());
            if (result.triggered()) {
                Vec3 effectPos = player.getEyePosition().add(player.getLookAngle().scale(0.65));
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.7f, 1.55f);
                serverLevel.sendParticles(ParticleTypes.WITCH,
                        effectPos.x, effectPos.y, effectPos.z, 10, 0.15, 0.15, 0.15, 0.04);
                serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                        effectPos.x, effectPos.y, effectPos.z, 3, 0.1, 0.1, 0.1, 0.02);

                EquipmentSlot pinSlot = hand == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                pinStack.hurtAndBreak(1, serverPlayer, pinSlot);
                VoodooDollItem.damageDoll(otherStack, 1, serverPlayer, otherHand);

                int pinCooldown = Math.max(8, doll.getTier().settings().cooldownTicks / 2);
                VoodooEffectDispatcher.addCooldown(serverPlayer, pinStack, pinCooldown);
                VoodooEffectDispatcher.addCooldown(serverPlayer, otherStack, pinCooldown);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.FAIL;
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
        if (result == InteractionResult.FAIL) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.pass(stack);
    }
    *///?}

    private void buildTooltip(ItemStack stack, Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.pin.hint")
                .withStyle(ChatFormatting.GRAY));
        if (stack.isDamageableItem()) {
            int max = stack.getMaxDamage();
            int remaining = Math.max(0, max - stack.getDamageValue());
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.durability", remaining, max)
                    .withStyle(ChatFormatting.DARK_GRAY));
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
