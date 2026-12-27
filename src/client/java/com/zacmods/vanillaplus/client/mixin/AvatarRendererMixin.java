package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.feature.ArmorHiding;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	/** Hide My Armor: leave out the armor pieces this player chose to hide. Only the drawing changes. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("RETURN"))
	private void zacs_vanillaplus$hideArmor(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		if (!(avatar instanceof Player player)) {
			return;
		}
		state.headEquipment = ArmorHiding.shownInstead(player, state.headEquipment);
		state.chestEquipment = ArmorHiding.shownInstead(player, state.chestEquipment);
		state.legsEquipment = ArmorHiding.shownInstead(player, state.legsEquipment);
		state.feetEquipment = ArmorHiding.shownInstead(player, state.feetEquipment);
	}
}
