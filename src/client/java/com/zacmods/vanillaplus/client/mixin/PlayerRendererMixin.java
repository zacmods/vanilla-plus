package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.feature.ArmorHiding;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.world.item.ItemStack;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
	/** Hide My Armor: leave out the armor pieces this player chose to hide. Only the drawing changes. */
	@Inject(method = "extractRenderState(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;F)V", at = @At("RETURN"))
	private void zacs_vanillaplus$hideArmor(AbstractClientPlayer player, PlayerRenderState state, float partialTick, CallbackInfo ci) {
		state.headEquipment = ArmorHiding.shownInstead(player, state.headEquipment);
		state.chestEquipment = ArmorHiding.shownInstead(player, state.chestEquipment);
		state.legsEquipment = ArmorHiding.shownInstead(player, state.legsEquipment);
		state.feetEquipment = ArmorHiding.shownInstead(player, state.feetEquipment);
	}
}
