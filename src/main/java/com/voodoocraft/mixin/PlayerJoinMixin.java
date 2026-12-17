package com.voodoocraft.mixin;

import com.voodoocraft.VoodooCraft;
import com.voodoocraft.engine.VoodooEffectDispatcher;
import com.voodoocraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
//? if >=26.3 {
import net.minecraft.util.Prediction;
//?}
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Grants a starter {@code Voodoo Grimoire} on a player's first join when enabled in config.
 */
@Mixin(PlayerList.class)
public abstract class PlayerJoinMixin {
    @Unique
    private static final String VOODOOCRAFT_RECEIVED_GRIMOIRE_TAG = "voodoocraft:received_grimoire";

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void voodoocraft$onPlaceNewPlayer(Connection connection, ServerPlayer player,
                                              CommonListenerCookie cookie, CallbackInfo ci) {
        if (!VoodooCraft.getConfig().giveGrimoireOnFirstJoin || player == null) {
            return;
        }
        //? if >=26.1 {
        boolean alreadyReceived = player.entityTags().contains(VOODOOCRAFT_RECEIVED_GRIMOIRE_TAG);
        //?} else {
        /*boolean alreadyReceived = player.getTags().contains(VOODOOCRAFT_RECEIVED_GRIMOIRE_TAG);
        *///?}
        if (alreadyReceived) {
            return;
        }
        player.addTag(VOODOOCRAFT_RECEIVED_GRIMOIRE_TAG);
        ItemStack grimoire = new ItemStack(ModItems.voodooGrimoire());
        if (!player.getInventory().add(grimoire)) {
            //? if >=26.3 {
            player.drop(grimoire, false, Prediction.SERVER_ONLY);
            //?} else {
            /*player.drop(grimoire, false);
            *///?}
        }
        VoodooEffectDispatcher.sendOverlay(
                player,
                Component.translatable("message.voodoocraft.grimoire.starter")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
        );
    }
}
