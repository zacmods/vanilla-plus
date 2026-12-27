package com.zacmods.vanillaplus.feature;

import com.zacmods.vanillaplus.VanillaPlusConfig;
import com.zacmods.vanillaplus.mixin.MobAccessor;
import com.zacmods.vanillaplus.platform.Platform;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cats and dogs get three commands: Follow, Sit and Stay.
 * <ul>
 * <li>Right-click switches between Follow and Sit, as in vanilla.</li>
 * <li>Sneak + right-click puts the pet on Stay: it lies down and leaves mobs alone. Anything that stands it up
 * (being hit, or another mod) ends Stay ({@link #onStoodUp}).</li>
 * <li>On Sit, a dog guards the area around its spot ({@link PetGuardGoal}).</li>
 * <li>A tamed cat chases nearby creepers off and comes back, unless it's on Stay ({@link CatCreeperGoal}).</li>
 * </ul>
 * The pet's state is kept in vanilla entity tags (the ones /tag uses), so it survives restarts, and removing
 * the mod just leaves a sitting pet.
 */
public final class Pets {
	public static final String STAY_TAG = "zacs_vanillaplus.stay";
	private static final String HOME_TAG_PREFIX = "zacs_vanillaplus.home:";

	private Pets() {
	}

	public static boolean isPet(Entity entity) {
		return entity instanceof Wolf || entity instanceof Cat;
	}

	/** Adds the mod's AI goals to a cat or dog when it loads into the world. */
	public static void onLoad(Entity entity, ServerLevel level) {
		if (entity instanceof Mob mob && entity instanceof OwnableEntity) {
			addGoal(mob, 0, new PetRegenGoal(mob));
		}
		if (entity instanceof TamableAnimal pet && isPet(pet) && isStaying(pet)) {
			if (pet.isOrderedToSit()) {
				Platform.get().setStayPose(pet, true);
			} else {
				setStay(pet, false); // stood up while on Stay, which older versions didn't notice
			}
		}
		if (entity instanceof Wolf wolf) {
			addGoal(wolf, 1, new PetGuardGoal(wolf));
		} else if (entity instanceof Cat cat) {
			addGoal(cat, 1, new CatCreeperGoal(cat));
		}
	}

	/** The same animal can load more than once. A second copy of a goal would, for one, make it heal twice as fast. */
	private static void addGoal(Mob mob, int priority, Goal goal) {
		GoalSelector goals = ((MobAccessor) mob).zacs_vanillaplus$goalSelector();
		if (goals.getAvailableGoals().stream().noneMatch(added -> added.getGoal().getClass() == goal.getClass())) {
			goals.addGoal(priority, goal);
		}
	}

	/**
	 * Something told the pet to stand: vanilla does when a dog is hit, and so can other mods. That ends Stay,
	 * or the pet would walk around while still drawn lying down.
	 */
	public static void onStoodUp(TamableAnimal pet) {
		if (!pet.level().isClientSide() && isPet(pet) && isStaying(pet)) {
			setStay(pet, false);
		}
	}

	public static InteractionResult onInteract(Player player, Level level, InteractionHand hand, Entity entity) {
		if (!VanillaPlusConfig.get().petCommands || !isPet(entity) || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		TamableAnimal pet = (TamableAnimal) entity;
		if (!pet.isTame() || !player.getUUID().equals(pet.getOwnerUUID())) {
			return InteractionResult.PASS;
		}
		if (!player.isShiftKeyDown()) {
			// A plain right-click on a pet that's on Stay: end Stay, and let vanilla switch it to Follow.
			if (!level.isClientSide() && isStaying(pet)) {
				setStay(pet, false);
			}
			return InteractionResult.PASS;
		}
		ItemStack held = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || pet.isFood(held) || held.getItem() instanceof DyeItem) {
			return InteractionResult.PASS; // feeding or dyeing works as usual, even while sneaking
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		boolean stay = !isStaying(pet);
		setStay(pet, stay);
		player.displayClientMessage(Component.translatable(stay ? "message.zacs_vanillaplus.pet.stay" : "message.zacs_vanillaplus.pet.sit", pet.getDisplayName()), true);
		return InteractionResult.SUCCESS;
	}

	public static boolean isStaying(TamableAnimal pet) {
		return pet.getTags().contains(STAY_TAG);
	}

	/**
	 * Whether the pet should be drawn lying down. Works on both the server and the player's game. This isn't
	 * saved: the Stay tag is what's saved, and this is set from it whenever the pet loads.
	 */
	public static boolean isStayingForDisplay(Entity pet) {
		return Platform.get().hasStayPose(pet);
	}

	/** Stay on: lie down and don't move. Stay off: back to Sit (guarding), if the pet is still sitting. */
	public static void setStay(TamableAnimal pet, boolean stay) {
		if (stay) {
			Platform.get().setStayPose(pet, true);
			pet.addTag(STAY_TAG);
			clearHome(pet);
			pet.getNavigation().stop();
			pet.setTarget(null);
			pet.setOrderedToSit(true);
			pet.setInSittingPose(true);
		} else {
			Platform.get().setStayPose(pet, false);
			pet.removeTag(STAY_TAG);
		}
		if (pet instanceof Cat cat) {
			cat.setLying(stay);
		}
	}

	/** Keeps a cat on Stay lying down (vanilla's own cat goals sometimes stand it up). */
	public static void keepPose(TamableAnimal pet) {
		if (pet instanceof Cat cat && isStaying(cat) && !cat.isLying()) {
			cat.setLying(true);
		}
	}

	public static BlockPos getHome(TamableAnimal pet) {
		for (String tag : pet.getTags()) {
			if (tag.startsWith(HOME_TAG_PREFIX)) {
				String[] xyz = tag.substring(HOME_TAG_PREFIX.length()).split(",");
				if (xyz.length == 3) {
					try {
						return new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
					} catch (NumberFormatException ignored) {
						// fall through and treat as no home
					}
				}
			}
		}
		return null;
	}

	public static void setHome(TamableAnimal pet, BlockPos pos) {
		clearHome(pet);
		pet.addTag(HOME_TAG_PREFIX + pos.getX() + "," + pos.getY() + "," + pos.getZ());
	}

	public static void clearHome(TamableAnimal pet) {
		for (String tag : pet.getTags().toArray(new String[0])) {
			if (tag.startsWith(HOME_TAG_PREFIX)) {
				pet.removeTag(tag);
			}
		}
	}
}
