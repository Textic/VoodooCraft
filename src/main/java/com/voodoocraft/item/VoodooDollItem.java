package com.voodoocraft.item;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.config.VoodooConfig;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.core.RitualDollData;
import com.voodoocraft.core.VoodooTier;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.registry.ModDataComponents;
import com.voodoocraft.ritual.OccultRitualEngine;
import com.voodoocraft.ritual.PossessionManager;
import com.voodoocraft.ritual.SoulLinkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.UseAnim;
import java.util.List;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.11 {
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Awakened sympathetic effigy bound to a living entity or player.
 * Supports charged telekinetic launching, offhand ritual tool combos (Pin, Flint &amp; Steel, Fire Charge,
 * Water Bucket, Snowball, Powder Snow Bucket), and world environmental hazards when dropped.
 */
public class VoodooDollItem extends Item {
    private static final int MAX_USE_TICKS = 72000;
    private static final float FULL_CHARGE_TICKS = 20.0f;

    private final VoodooTier tier;

    public VoodooDollItem(VoodooTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public VoodooTier getTier() {
        return this.tier;
    }

    @Nullable
    public static BoundTarget getBoundTarget(ItemStack stack) {
        return stack.get(ModDataComponents.boundTarget());
    }

    public static void setBoundTarget(ItemStack stack, BoundTarget target) {
        syncMaxDurability(stack);
        stack.set(ModDataComponents.boundTarget(), target);
    }

    public static void clearBoundTarget(ItemStack stack) {
        stack.remove(ModDataComponents.boundTarget());
    }

    public static boolean isBound(ItemStack stack) {
        return stack.has(ModDataComponents.boundTarget());
    }

    @Nullable
    public static RitualDollData getRitualData(ItemStack stack) {
        return stack.get(ModDataComponents.ritualDoll());
    }

    public static void setRitualData(ItemStack stack, RitualDollData data) {
        syncMaxDurability(stack);
        stack.remove(ModDataComponents.boundTarget());
        stack.set(ModDataComponents.ritualDoll(), data);
    }

    public static void clearRitualData(ItemStack stack) {
        stack.remove(ModDataComponents.ritualDoll());
    }

    public static boolean hasRitualData(ItemStack stack) {
        return stack.has(ModDataComponents.ritualDoll());
    }

    public static boolean isSoulLinkDoll(ItemStack stack) {
        RitualDollData data = getRitualData(stack);
        return data != null && data.isSoulLink();
    }

    /**
     * Returns {@code true} if the doll can channel standard voodoo curses (either single-bound
     * or an active Soul-Link Voodoo Doll channeling curses across all linked souls).
     */
    public static boolean isCurseActiveDoll(ItemStack stack) {
        return isBound(stack) || isSoulLinkDoll(stack);
    }

    public static boolean isBoundOrRitual(ItemStack stack) {
        return isBound(stack) || hasRitualData(stack);
    }

    public static boolean isEternal(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.eternal()));
    }

    public static void setEternal(ItemStack stack) {
        stack.set(ModDataComponents.eternal(), Boolean.TRUE);
        stack.setDamageValue(0);
        stack.remove(DataComponents.DAMAGE);
        stack.remove(DataComponents.MAX_DAMAGE);
    }

    public static void syncMaxDurability(ItemStack stack) {
        if (!(stack.getItem() instanceof VoodooDollItem doll)) {
            return;
        }
        if (isEternal(stack)) {
            stack.remove(DataComponents.DAMAGE);
            stack.remove(DataComponents.MAX_DAMAGE);
            return;
        }
        int configured = Math.max(1, doll.getTier().settings().durability);
        Integer currentMax = stack.get(DataComponents.MAX_DAMAGE);
        if (currentMax == null || currentMax != configured) {
            stack.set(DataComponents.MAX_DAMAGE, configured);
            if (stack.getDamageValue() > configured) {
                stack.setDamageValue(configured);
            }
        }
        if (!stack.has(DataComponents.DAMAGE)) {
            stack.set(DataComponents.DAMAGE, 0);
        }
    }

    /**
     * Applies durability wear to a Voodoo Doll stack.
     *
     * @return {@code true} if the doll shattered from reaching max damage.
     */
    public static boolean damageDoll(ItemStack stack, int amount, @Nullable ServerPlayer owner,
                                     @Nullable InteractionHand hand) {
        if (isEternal(stack)) {
            syncMaxDurability(stack);
            return false;
        }
        syncMaxDurability(stack);
        if (amount <= 0) {
            return false;
        }
        if (owner != null && owner.hasInfiniteMaterials()) {
            return false;
        }
        int max = Math.max(1, stack.getMaxDamage());
        int nextDamage = stack.getDamageValue() + amount;
        if (nextDamage >= max) {
            Component dollName = stack.getHoverName().copy();
            stack.setDamageValue(max);
            stack.shrink(1);
            if (owner != null) {
                VoodooEffectDispatcher.sendOverlay(owner,
                        Component.translatable("message.voodoocraft.curse.doll_shattered", dollName)
                                .withStyle(ChatFormatting.DARK_RED));
                if (owner.level() instanceof ServerLevel sl) {
                    sl.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                            SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.55f);
                }
            }
            return true;
        }
        stack.setDamageValue(nextDamage);
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        if (isEternal(stack)) {
            return false;
        }
        return super.isBarVisible(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isBound(stack) || hasRitualData(stack) || isEternal(stack) || super.isFoil(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return MAX_USE_TICKS;
    }

    //? if >=1.21.11 {
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }
    //?} else {
    /*@Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }
    *///?}

    private static void cleanupStaleSoulLink(ItemStack stack, ServerLevel level) {
        RitualDollData data = getRitualData(stack);
        if (data != null && data.isSoulLink()) {
            if (data.linkGroupId().isEmpty()
                    || !SoulLinkManager.isGroupActive(level.getServer(), data.linkGroupId().get())) {
                clearRitualData(stack);
            }
        }
    }

    //? if >=1.21.11 {
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (level.getGameTime() % 20L == 0L) {
            cleanupStaleSoulLink(stack, level);
        }
    }
    //?} else {
    /*@Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (level instanceof ServerLevel serverLevel && serverLevel.getGameTime() % 20L == 0L) {
            cleanupStaleSoulLink(stack, serverLevel);
        }
    }
    *///?}

    private InteractionResult handleUse(Level level, Player player, InteractionHand hand) {
        ItemStack dollStack = player.getItemInHand(hand);
        syncMaxDurability(dollStack);

        RitualDollData ritualData = getRitualData(dollStack);
        if (ritualData != null) {
            if (ritualData.isSoulLink()) {
                if (level instanceof ServerLevel serverLevel) {
                    cleanupStaleSoulLink(dollStack, serverLevel);
                    if (!isSoulLinkDoll(dollStack)) {
                        return InteractionResult.PASS;
                    }
                }
                // Soul-Link Voodoo Dolls work as full Voodoo Dolls across ALL linked souls!
            } else {
                return handleRitualDollUse(level, player, hand, dollStack, ritualData);
            }
        }

        if (!isCurseActiveDoll(dollStack)) {
            return InteractionResult.PASS;
        }

        if (VoodooEffectDispatcher.isOnCooldown(player, dollStack)) {
            return InteractionResult.FAIL;
        }

        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack otherStack = player.getItemInHand(otherHand);

        if (isOffhandComboItem(otherStack)) {
            return executeOffhandCombo(level, player, hand, dollStack, otherHand, otherStack);
        }

        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    private InteractionResult handleRitualDollUse(Level level, Player player, InteractionHand hand,
                                                  ItemStack dollStack, RitualDollData ritual) {
        if (VoodooEffectDispatcher.isOnCooldown(player, dollStack)) {
            return InteractionResult.FAIL;
        }

        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        int effectiveTier = this.tier == VoodooTier.ABYSSAL ? 3 : (this.tier == VoodooTier.SOUL ? 2 : 1);
        if (ritual.isPossession()) {
            if (ritual.souls().isEmpty()) {
                return InteractionResult.FAIL;
            }
            // Abyssal doll allows cross-dimension (tier 3); Straw/Soul allow same-dimension (tier 2)
            int possessionTier = this.tier == VoodooTier.ABYSSAL ? 3 : 2;
            boolean started = PossessionManager.startPossession(
                    serverLevel, null, serverPlayer, ritual.souls().get(0), possessionTier
            );
            if (!started) {
                return InteractionResult.FAIL;
            }
            // Strip the Possession spell once used so the player must re-forge it on the Altar
            clearRitualData(dollStack);
            damageDoll(dollStack, 20, serverPlayer, hand);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, 40);
            return InteractionResult.SUCCESS;
        }

        if (ritual.isSoulSwap()) {
            if (ritual.souls().isEmpty()) {
                return InteractionResult.FAIL;
            }
            boolean swapped = OccultRitualEngine.executeSoulSwap(
                    serverLevel, serverPlayer.blockPosition(), serverPlayer, ritual.souls(), effectiveTier
            );
            if (!swapped) {
                return InteractionResult.FAIL;
            }
            damageDoll(dollStack, 16, serverPlayer, hand);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, 200);
            return InteractionResult.SUCCESS;
        }

        if (ritual.isHexTransfer()) {
            if (ritual.souls().isEmpty()) {
                return InteractionResult.FAIL;
            }
            boolean transferred = OccultRitualEngine.executeHexTransfer(
                    serverLevel, serverPlayer.blockPosition(), serverPlayer, ritual.souls().get(0)
            );
            if (!transferred) {
                return InteractionResult.FAIL;
            }
            damageDoll(dollStack, 12, serverPlayer, hand);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, 120);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    private static boolean isOffhandComboItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof VoodooPinItem
                || stack.getItem() instanceof FlintAndSteelItem
                || stack.is(Items.FIRE_CHARGE)
                || stack.is(Items.WATER_BUCKET)
                || stack.is(Items.SNOWBALL)
                || stack.is(Items.POWDER_SNOW_BUCKET);
    }

    private InteractionResult executeOffhandCombo(Level level, Player player, InteractionHand dollHand,
                                                  ItemStack dollStack, InteractionHand toolHand,
                                                  ItemStack toolStack) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        Vec3 handPos = player.getEyePosition().add(player.getLookAngle().scale(0.65));
        EquipmentSlot toolSlot = toolHand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        int baseCooldown = Math.max(8, this.tier.settings().cooldownTicks);

        if (toolStack.getItem() instanceof VoodooPinItem) {
            if (VoodooEffectDispatcher.isOnCooldown(serverPlayer, toolStack)) {
                return InteractionResult.FAIL;
            }
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyStab(
                    serverLevel, serverPlayer, dollStack, this.tier);
            if (!result.triggered()) {
                return InteractionResult.FAIL;
            }
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.7f, 1.55f);
            serverLevel.sendParticles(ParticleTypes.WITCH, handPos.x, handPos.y, handPos.z, 10, 0.15, 0.15, 0.15, 0.04);
            toolStack.hurtAndBreak(1, serverPlayer, toolSlot);
            damageDoll(dollStack, 1, serverPlayer, dollHand);
            int cd = Math.max(8, baseCooldown / 2);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, cd);
            VoodooEffectDispatcher.addCooldown(serverPlayer, toolStack, cd);
            return InteractionResult.SUCCESS;
        }

        if (toolStack.getItem() instanceof FlintAndSteelItem || toolStack.is(Items.FIRE_CHARGE)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyBurn(
                    serverLevel, player.position(), serverPlayer, dollStack, this.tier, true);
            if (!result.triggered()) {
                return InteractionResult.FAIL;
            }
            boolean isCharge = toolStack.is(Items.FIRE_CHARGE);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    isCharge ? SoundEvents.FIRECHARGE_USE : SoundEvents.FLINTANDSTEEL_USE,
                    SoundSource.PLAYERS, 0.85f, 1.0f);
            serverLevel.sendParticles(ParticleTypes.FLAME, handPos.x, handPos.y, handPos.z, 12, 0.2, 0.2, 0.2, 0.04);
            if (isCharge) {
                if (!serverPlayer.hasInfiniteMaterials()) {
                    toolStack.shrink(1);
                }
            } else {
                toolStack.hurtAndBreak(1, serverPlayer, toolSlot);
            }
            damageDoll(dollStack, 2, serverPlayer, dollHand);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, baseCooldown);
            return InteractionResult.SUCCESS;
        }

        if (toolStack.is(Items.WATER_BUCKET)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyDrown(
                    serverLevel, player.position(), serverPlayer, dollStack, this.tier, true);
            if (!result.triggered()) {
                return InteractionResult.FAIL;
            }
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.85f, 1.15f);
            serverLevel.sendParticles(ParticleTypes.SPLASH, handPos.x, handPos.y, handPos.z, 14, 0.25, 0.2, 0.25, 0.05);
            damageDoll(dollStack, 2, serverPlayer, dollHand);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, baseCooldown);
            return InteractionResult.SUCCESS;
        }

        if (toolStack.is(Items.SNOWBALL) || toolStack.is(Items.POWDER_SNOW_BUCKET)) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyFreeze(
                    serverLevel, player.position(), serverPlayer, dollStack, this.tier, true);
            if (!result.triggered()) {
                return InteractionResult.FAIL;
            }
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.8f, 1.2f);
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, handPos.x, handPos.y, handPos.z, 14, 0.2, 0.2, 0.2, 0.04);
            if (toolStack.is(Items.SNOWBALL) && !serverPlayer.hasInfiniteMaterials()) {
                toolStack.shrink(1);
            }
            damageDoll(dollStack, 2, serverPlayer, dollHand);
            VoodooEffectDispatcher.addCooldown(serverPlayer, dollStack, baseCooldown);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    private boolean handleReleaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        if (!(livingEntity instanceof Player player)) {
            return false;
        }
        if (!isCurseActiveDoll(stack)) {
            return false;
        }

        int usedTicks = getUseDuration(stack, livingEntity) - timeCharged;
        if (usedTicks < 3) {
            return false;
        }

        float charge = Math.min(1.0f, usedTicks / FULL_CHARGE_TICKS);
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            VoodooEffectDispatcher.CurseResult result = VoodooEffectDispatcher.applyLaunch(
                    serverLevel, serverPlayer, stack, this.tier, charge);
            if (result.triggered()) {
                Vec3 effectPos = player.getEyePosition().add(player.getLookAngle().scale(0.8));
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.35f);
                serverLevel.sendParticles(ParticleTypes.PORTAL,
                        effectPos.x, effectPos.y, effectPos.z, 16, 0.25, 0.25, 0.25, 0.2);
                serverLevel.sendParticles(ParticleTypes.SOUL,
                        effectPos.x, effectPos.y, effectPos.z, 6, 0.2, 0.2, 0.2, 0.04);

                InteractionHand usedHand = player.getMainHandItem() == stack
                        ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                damageDoll(stack, 2, serverPlayer, usedHand);
                VoodooEffectDispatcher.addSharedDollCooldown(serverPlayer, Math.max(8, this.tier.settings().cooldownTicks));
                return true;
            }
        }
        return false;
    }

    //? if >=1.21.11 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return handleUse(level, player, hand);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        return handleReleaseUsing(stack, level, livingEntity, timeCharged);
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = handleUse(level, player, hand);
        if (result == InteractionResult.CONSUME) {
            return InteractionResultHolder.consume(stack);
        }
        if (result == InteractionResult.SUCCESS) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (result == InteractionResult.FAIL) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        handleReleaseUsing(stack, level, livingEntity, timeCharged);
    }
    *///?}

    private void buildTooltip(ItemStack stack, Consumer<Component> tooltipAdder) {
        VoodooConfig.TierSettings settings = this.tier.settings();
        tooltipAdder.accept(Component.translatable(this.tier.translationKey())
                .withStyle(this.tier.color(), ChatFormatting.BOLD));

        RitualDollData ritual = getRitualData(stack);
        BoundTarget target = getBoundTarget(stack);
        if (ritual != null) {
            tooltipAdder.accept(Component.translatable(ritual.translationKey())
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            if (!ritual.souls().isEmpty()) {
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < ritual.souls().size(); i++) {
                    if (i > 0) {
                        names.append(", ");
                    }
                    names.append(ritual.souls().get(i).targetName());
                }
                tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ritual_doll.souls", names.toString())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (ritual.isSoulLink()) {
                tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ritual_doll.soul_link_hint")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            } else {
                tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.ritual_doll.cast_hint")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        } else if (target != null) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.bound_to", target.targetName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.target_entity", target.entityTypeId())
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.unbound")
                    .withStyle(ChatFormatting.DARK_GRAY));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.doll.unbound_hint")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }

        if (settings.crossDimensional) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.range.cross_dimension")
                    .withStyle(ChatFormatting.DARK_AQUA));
        } else if (settings.maxRange > 0) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.range", (int) Math.round(settings.maxRange))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.range", "Unlimited")
                    .withStyle(ChatFormatting.AQUA));
        }

        if (isEternal(stack)) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.eternal")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            int maxDurability = Math.max(1, settings.durability);
            int remaining = Math.max(0, maxDurability - stack.getDamageValue());
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.durability", remaining, maxDurability)
                    .withStyle(ChatFormatting.GRAY));
            if (VoodooCraft.getConfig().enableNetherStarInfusion) {
                tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.eternal_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        String cooldownSeconds = String.format(Locale.ROOT, "%.1f", settings.cooldownTicks / 20.0f);
        tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.cooldown", cooldownSeconds)
                .withStyle(ChatFormatting.GRAY));

        if (target != null) {
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.doll.bound_hint")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            tooltipAdder.accept(Component.translatable("tooltip.voodoocraft.doll.cleanse_hint")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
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
