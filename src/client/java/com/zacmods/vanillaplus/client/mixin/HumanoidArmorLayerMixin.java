package com.zacmods.vanillaplus.client.mixin;

import com.zacmods.vanillaplus.feature.ArmorHiding;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
	/** Hide My Armor: a hidden armor piece is drawn as if nothing were worn there. Only the drawing changes.
	 * Every renderArmorPiece: NeoForge adds a second one that does the drawing. */
	@Redirect(method = "renderArmorPiece*", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack zacs_vanillaplus$hideArmor(LivingEntity entity, EquipmentSlot slot) {
		ItemStack stack = entity.getItemBySlot(slot);
		return entity instanceof Player player && ArmorHiding.hides(player, stack) ? ItemStack.EMPTY : stack;
	}
}
