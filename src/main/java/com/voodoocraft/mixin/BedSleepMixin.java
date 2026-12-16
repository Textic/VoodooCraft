package com.voodoocraft.mixin;

import com.mojang.datafixers.util.Either;
import com.voodoocraft.VoodooCraft;
import com.voodoocraft.core.BoundTarget;
import com.voodoocraft.data.BedOwnerSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
//? if >=26.3 {
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.block.AbstractBedBlock;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Records both halves of a bed in {@link BedOwnerSavedData} whenever a player sleeps in it,
 * enabling Taglock Needle extraction from beds.
 */
@Mixin(ServerPlayer.class)
public abstract class BedSleepMixin {

    //? if >=26.3 {
    @Inject(method = "startSleepInBed", at = @At("RETURN"))
    private void voodoocraft$onStartSleepInBed(AbstractBedBlock bedBlock, BlockState state, BedRule bedRule,
                                               BlockPos pos,
                                               CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        voodoocraft$recordSleeperIfSucceeded(pos, cir.getReturnValue());
    }
    //?} else {
    /*@Inject(method = "startSleepInBed", at = @At("RETURN"))
    private void voodoocraft$onStartSleepInBed(BlockPos pos,
                                               CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        voodoocraft$recordSleeperIfSucceeded(pos, cir.getReturnValue());
    }
    *///?}

    @Unique
    private void voodoocraft$recordSleeperIfSucceeded(BlockPos pos, Either<Player.BedSleepingProblem, Unit> result) {
        if (!VoodooCraft.getConfig().enableBedTaglocks || result == null || result.right().isEmpty()) {
            return;
        }
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (!(self.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockState state = serverLevel.getBlockState(pos);
        if (!BedOwnerSavedData.isBedBlock(state)) {
            return;
        }
        BoundTarget sleeper = new BoundTarget(
                self.getUUID(),
                self.getName().getString(),
                true,
                EntityType.getKey(self.getType()).toString(),
                Optional.empty()
        );
        BedOwnerSavedData.get(serverLevel).recordSleeper(pos, state, sleeper);
    }
}
