package com.voodoocraft.item;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.data.BedOwnerSavedData;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.util.VoodooDamageHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.11 {
import net.minecraft.world.item.component.TooltipDisplay;
//?} else {
/*import java.util.List;
import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Essence extraction needle capable of collecting a taglock directly from living creatures,
 * stealthily from behind a player's back, or from the last sleeper of a bed.
 */
public class TaglockNeedleItem extends Item {

    public TaglockNeedleItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static BoundTarget getBoundTarget(ItemStack stack) {
        return stack.get(ModDataComponents.boundTarget());
    }

    public static void setBoundTarget(ItemStack stack, BoundTarget target) {
        stack.set(ModDataComponents.boundTarget(), target);
    }

    public static void clearBoundTarget(ItemStack stack) {
        stack.remove(ModDataComponents.boundTarget());
    }

    public static boolean isFilled(ItemStack stack) {
        return stack.has(ModDataComponents.boundTarget());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isFilled(stack) || super.isFoil(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget,
                                                  InteractionHand usedHand) {
        Vec3 effectPos = interactionTarget.position().add(0.0, interactionTarget.getBbHeight() * 0.6, 0.0);
        return extractFromEntity(stack, player, interactionTarget, usedHand, effectPos);
    }

    /**
     * Extracts a taglock from {@code interactionTarget} and plays non-stealth feedback at {@code effectPos}.
     * Called both by {@link #interactLivingEntity} and by {@code PlayerInteractMixin} for multi-part
     * entities such as {@code EnderDragonPart}.
     */
    public InteractionResult extractFromEntity(ItemStack stack, Player player, LivingEntity interactionTarget,
                                               InteractionHand usedHand, Vec3 effectPos) {
        if (isFilled(stack)) {
            if (!player.level().isClientSide()) {
                VoodooEffectDispatcher.sendOverlay(player,
                        Component.translatable("message.voodoocraft.taglock.already_filled")
                                .withStyle(ChatFormatting.YELLOW));
            }
            return InteractionResult.CONSUME;
        }

        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        VoodooConfig config = VoodooCraft.getConfig();
        if (!interactionTarget.isAlive() || interactionTarget.isRemoved()) {
            VoodooEffectDispatcher.sendOverlay(player,
                    Component.translatable("message.voodoocraft.taglock.invalid_target")
                            .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        if (interactionTarget instanceof Player && !config.allowPvpPlayers) {
            VoodooEffectDispatcher.sendOverlay(player,
                    Component.translatable("message.voodoocraft.taglock.invalid_target")
                            .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        boolean stealthExtraction = false;
        if (config.enableStealthBackTaglock && player.isCrouching()) {
            Vec3 targetLook = interactionTarget.getLookAngle();
            Vec3 targetLookXZ = new Vec3(targetLook.x, 0.0, targetLook.z);
            Vec3 toAttackerXZ = new Vec3(
                    player.getX() - interactionTarget.getX(),
                    0.0,
                    player.getZ() - interactionTarget.getZ()
            );
            if (targetLookXZ.lengthSqr() > 1.0E-5 && toAttackerXZ.lengthSqr() > 1.0E-5) {
                double dot = targetLookXZ.normalize().dot(toAttackerXZ.normalize());
                if (dot < -0.5) {
                    stealthExtraction = true;
                }
            }
        }

        String targetName = interactionTarget.getName().getString();
        String entityTypeId = EntityType.getKey(interactionTarget.getType()).toString();
        BoundTarget boundTarget = new BoundTarget(
                interactionTarget.getUUID(),
                targetName,
                interactionTarget instanceof Player,
                entityTypeId,
                Optional.of(player.getUUID())
        );

        ItemStack heldStack = player.getItemInHand(usedHand);
        if (heldStack.getItem() instanceof TaglockNeedleItem) {
            setBoundTarget(heldStack, boundTarget);
        } else {
            setBoundTarget(stack, boundTarget);
        }

        if (!stealthExtraction) {
            VoodooDamageHelper.hurt(serverLevel, interactionTarget, serverLevel.damageSources().thorns(player), 0.5f);
            serverLevel.playSound(null, effectPos.x, effectPos.y, effectPos.z,
                    SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.65f, 1.35f);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    effectPos.x, effectPos.y, effectPos.z, 5, 0.2, 0.2, 0.2, 0.04);
        }

        VoodooEffectDispatcher.sendOverlay(player,
                Component.translatable("message.voodoocraft.taglock.collected", targetName)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));

        if (player instanceof ServerPlayer serverPlayer) {
            VoodooDamageHelper.awardAdvancement(serverPlayer, "first_taglock");
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);

        if (!BedOwnerSavedData.isBedBlock(state) || !VoodooCraft.getConfig().enableBedTaglocks) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (isFilled(stack)) {
            if (!level.isClientSide() && player != null) {
                VoodooEffectDispatcher.sendOverlay(player,
                        Component.translatable("message.voodoocraft.taglock.already_filled")
                                .withStyle(ChatFormatting.YELLOW));
            }
            return InteractionResult.CONSUME;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        Optional<BoundTarget> sleeperOpt = BedOwnerSavedData.get(serverLevel).getSleeperForBed(pos, state);
        if (sleeperOpt.isEmpty()) {
            if (player != null) {
                VoodooEffectDispatcher.sendOverlay(player,
                        Component.translatable("message.voodoocraft.taglock.bed_empty")
                                .withStyle(ChatFormatting.GRAY));
            }
            return InteractionResult.CONSUME;
        }

        BoundTarget sleeper = sleeperOpt.get();
        if (sleeper.isPlayer() && !VoodooCraft.getConfig().allowPvpPlayers) {
            if (player != null) {
                VoodooEffectDispatcher.sendOverlay(player,
                        Component.translatable("message.voodoocraft.taglock.invalid_target")
                                .withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }

        BoundTarget stamped = player != null ? sleeper.withOwner(player.getUUID()) : sleeper;
        setBoundTarget(stack, stamped);

        serverLevel.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.7f, 1.4f);
        serverLevel.sendParticles(ParticleTypes.SOUL,
                pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                8, 0.25, 0.15, 0.25, 0.02);

        if (player != null) {
            VoodooEffectDispatcher.sendOverlay(player,
                    Component.translatable("message.voodoocraft.taglock.collected_bed", sleeper.targetName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (player instanceof ServerPlayer serverPlayer) {
            VoodooDamageHelper.awardAdvancement(serverPlayer, "first_taglock");
        }

        return InteractionResult.SUCCESS;
    }

    private InteractionResult handleSelfDraw(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || isFilled(stack)) {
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
            if (player.getHealth() > 1.0f) {
                VoodooDamageHelper.hurt(serverLevel, player, serverLevel.damageSources().thorns(player), 0.5f);
            }
            double fxY = player.getY() + player.getBbHeight() * 0.6;
            serverLevel.playSound(null, player.getX(), fxY, player.getZ(),
                    SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.65f, 1.35f);
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    player.getX(), fxY, player.getZ(), 5, 0.2, 0.2, 0.2, 0.04);
            VoodooEffectDispatcher.sendOverlay(player,
                    Component.translatable("message.voodoocraft.taglock.collected_self")
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
            if (player instanceof ServerPlayer serverPlayer) {
                VoodooDamageHelper.awardAdvancement(serverPlayer, "first_taglock");
            }
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.21.11 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return handleSelfDraw(level, player, hand);
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = handleSelfDraw(level, player, hand);
        if (result == InteractionResult.SUCCESS) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.pass(stack);
    }
    *///?}

    private void buildTooltip(ItemStack stack, Consumer<Component> tooltipAdder) {
        BoundTarget target = getBoundTarget(stack);
        if (target != null) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.taglock.filled", target.targetName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.target_entity", target.entityTypeId())
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.taglock.empty")
                    .withStyle(ChatFormatting.GRAY));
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
