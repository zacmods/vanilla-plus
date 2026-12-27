package com.zacmods.vanillaplus.test;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.zacmods.vanillaplus.ModEnchantments;
import com.zacmods.vanillaplus.VanillaPlus;
import com.zacmods.vanillaplus.deathbox.DeathBoxes;
import com.zacmods.vanillaplus.feature.Pets;
import com.zacmods.vanillaplus.feature.XpRepair;

import net.fabricmc.fabric.api.entity.FakePlayer;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-game checks of the features, run on a headless server during every build. */
public class VanillaPlusGameTests {
	/** An empty 12x8x12 area with a stone floor (AllTests lays it), so tests don't spill into each other. */
	private static final String ARENA = "zacs_vanillaplus_test:arena";

	private static ItemStack enchanted(GameTestHelper helper, Item item, Enchantment enchantment, int level) {
		ItemStack stack = new ItemStack(item);
		stack.enchant(enchantment, level);
		return stack;
	}

	private static ServerPlayer player(GameTestHelper helper, String name) {
		return FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
	}

	/**
	 * Puts the player a few blocks in front of (towards -Z of) a wall block, eyes level with it, looking at it.
	 * Works however the test area is rotated.
	 */
	private static void standFacing(GameTestHelper helper, ServerPlayer player, BlockPos wallBlock, double distance) {
		Vec3 eyes = helper.absoluteVec(new Vec3(wallBlock.getX() + 0.5, wallBlock.getY() + 0.5, wallBlock.getZ() + 0.5 - distance));
		player.setPos(eyes.subtract(0, player.getEyeHeight(), 0));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(helper.absolutePos(wallBlock)));
	}

	/** Whether the item lies anywhere in the test's area. */
	private static boolean dropped(GameTestHelper helper, net.minecraft.world.item.Item item) {
		var area = new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(11, 8, 11).inflate(1);
		return !helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area, e -> e.getItem().is(item)).isEmpty();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}

	@GameTest(structure = ARENA)
	public void veinMinerMinesTheWholeVein(GameTestHelper helper) {
		BlockPos[] vein = {new BlockPos(1, 1, 1), new BlockPos(2, 1, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 2)};
		for (BlockPos pos : vein) {
			helper.setBlock(pos, Blocks.IRON_ORE);
		}
		helper.setBlock(new BlockPos(1, 1, 2), Blocks.COAL_ORE); // touching, but a different ore: stays
		ServerPlayer player = player(helper, "VeinTest");
		player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 0))));
		player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_PICKAXE, ModEnchantments.VEIN_MINER, 1));
		player.gameMode.destroyBlock(helper.absolutePos(vein[0]));
		helper.succeedWhen(() -> {
			for (BlockPos pos : vein) {
				helper.assertBlockNotPresent(Blocks.IRON_ORE, pos);
			}
			helper.assertBlockPresent(Blocks.COAL_ORE, new BlockPos(1, 1, 2));
		});
	}

	@GameTest(structure = ARENA)
	public void areaMinerMinesThreeByThree(GameTestHelper helper) {
		for (int x = 0; x < 3; x++) {
			for (int y = 1; y < 4; y++) {
				helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
			}
		}
		helper.setBlock(new BlockPos(1, 2, 4), Blocks.STONE); // behind the wall: stays
		ServerPlayer player = player(helper, "AreaTest");
		BlockPos center = helper.absolutePos(new BlockPos(1, 2, 3));
		standFacing(helper, player, new BlockPos(1, 2, 3), 2.0);
		player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_PICKAXE, ModEnchantments.AREA_MINER, 1));
		boolean broke = player.gameMode.destroyBlock(center);
		StringBuilder left = new StringBuilder();
		for (int x = 0; x < 3; x++) {
			for (int y = 1; y < 4; y++) {
				if (helper.getBlockState(new BlockPos(x, y, 3)).is(Blocks.STONE)) {
					left.append(" ").append(x).append(",").append(y);
				}
			}
		}
		check(helper, left.isEmpty(), "center broke=" + broke + ", player at " + player.position() + " yRot=" + player.getYRot()
				+ " xRot=" + player.getXRot() + ", stone left at" + left + ", hand=" + player.getMainHandItem());
		helper.succeedWhen(() -> {
			for (int x = 0; x < 3; x++) {
				for (int y = 1; y < 4; y++) {
					helper.assertBlockNotPresent(Blocks.STONE, new BlockPos(x, y, 3));
				}
			}
			helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 2, 4));
		});
	}

	@GameTest(structure = ARENA)
	public void anvilIsNeverTooExpensive(GameTestHelper helper) {
		ServerPlayer player = player(helper, "AnvilTest");
		AnvilMenu menu = new AnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
		ItemStack sword = enchanted(helper, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 3);
		sword.setRepairCost(63);
		ItemStack other = enchanted(helper, Items.DIAMOND_SWORD, Enchantments.UNBREAKING, 3);
		other.setRepairCost(63);
		menu.getSlot(AnvilMenu.INPUT_SLOT).set(sword);
		menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(other);
		menu.createResult();
		check(helper, !menu.getSlot(AnvilMenu.RESULT_SLOT).getItem().isEmpty(), "anvil gave no result (Too Expensive)");
		check(helper, menu.getCost() <= 39, "anvil cost " + menu.getCost() + " is over 39");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void enchantingTableOffersToolEnchantmentsOnTheRightTools(GameTestHelper helper) {
		var onAxe = net.minecraft.world.item.enchantment.EnchantmentHelper.getAvailableEnchantmentResults(30, new ItemStack(Items.DIAMOND_AXE), false).stream().map(e -> e.enchantment).toList();
		var onPickaxe = net.minecraft.world.item.enchantment.EnchantmentHelper.getAvailableEnchantmentResults(30, new ItemStack(Items.DIAMOND_PICKAXE), false).stream().map(e -> e.enchantment).toList();
		check(helper, onAxe.contains(ModEnchantments.LUMBERJACK) && !onAxe.contains(ModEnchantments.VEIN_MINER) && !onAxe.contains(ModEnchantments.AREA_MINER), "an axe should be offered Lumberjack only");
		check(helper, !onPickaxe.contains(ModEnchantments.LUMBERJACK) && onPickaxe.contains(ModEnchantments.VEIN_MINER) && onPickaxe.contains(ModEnchantments.AREA_MINER), "a pickaxe should be offered Vein Miner and Area Miner");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void boomShieldCutsSonicBoomDamage(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
		zombie.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, ModEnchantments.BOOM_SHIELD, 4));
		Warden warden = helper.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(3, 1, 3));
		ServerLevel level = helper.getLevel();
		float before = zombie.getHealth();
		zombie.hurt(level.damageSources().sonicBoom(warden), 10.0F);
		float taken = before - zombie.getHealth();
		check(helper, Math.abs(taken - 2.0F) < 0.01F, "Boom Shield IV should cut a 10 damage sonic boom to 2, took " + taken);
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void wardenDropsANetherStar(GameTestHelper helper) {
		Warden warden = helper.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(2, 1, 2));
		warden.kill();
		helper.succeedWhen(() -> check(helper, dropped(helper, Items.NETHER_STAR), "nothing dropped: " + Items.NETHER_STAR));
	}

	@GameTest(structure = ARENA)
	public void witherSkeletonAlwaysDropsASkullAt100Percent(GameTestHelper helper) {
		var config = com.zacmods.vanillaplus.VanillaPlusConfig.get();
		var before = config.witherSkullDrop;
		ServerPlayer player = player(helper, "SkullTest");
		var skeleton = helper.spawnWithNoFreeWill(EntityType.WITHER_SKELETON, new BlockPos(2, 1, 2));
		ServerLevel level = helper.getLevel();
		config.witherSkullDrop = com.zacmods.vanillaplus.VanillaPlusConfig.WitherSkullDrop.ALWAYS;
		try {
			skeleton.hurt(level.damageSources().playerAttack(player), 1000.0F);
		} finally {
			config.witherSkullDrop = before;
		}
		helper.succeedWhen(() -> check(helper, dropped(helper, Items.WITHER_SKELETON_SKULL), "nothing dropped: " + Items.WITHER_SKELETON_SKULL));
	}

	/** Items another mod drops for the dying player (Trinkets slots, say) go into the box too. */
	@GameTest(structure = ARENA, maxTicks = 100)
	public void deathBoxTakesItemsOtherModsDrop(GameTestHelper helper) {
		ServerPlayer player = player(helper, "BoxOthersTest");
		BlockPos spot = new BlockPos(1, 1, 1);
		BlockPos abs = helper.absolutePos(spot);
		player.setPos(Vec3.atBottomCenterOf(abs));
		player.getInventory().add(new ItemStack(Items.DIAMOND, 5));

		com.zacmods.vanillaplus.deathbox.DeathDrops.begin(player);
		net.minecraft.world.entity.item.ItemEntity amulet = new net.minecraft.world.entity.item.ItemEntity(
				helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, new ItemStack(Items.EMERALD));
		check(helper, helper.getLevel().addFreshEntity(amulet), "spawning a held-back item should still report success");
		java.util.List<ItemStack> others = com.zacmods.vanillaplus.deathbox.DeathDrops.finish();
		check(helper, others.size() == 1 && others.get(0).is(Items.EMERALD), "the emerald should have been held back, got " + others);
		check(helper, DeathBoxes.store(player, others), "the box should be made");
		com.zacmods.vanillaplus.deathbox.DeathDrops.stored();

		helper.runAfterDelay(5, () -> {
			helper.assertBlockPresent(DeathBoxes.BLOCK, spot);
			check(helper, emeraldsNear(helper, abs) == 0, "the emerald should be in the box, not on the ground");
			helper.succeed();
		});
	}

	/** With no box (the feature off, Keep Inventory...), held-back items come back as the other mod dropped them. */
	@GameTest(structure = ARENA, maxTicks = 40)
	public void heldBackDeathDropsAreReleased(GameTestHelper helper) {
		ServerPlayer player = player(helper, "ReleaseTest");
		BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 1));
		player.setPos(Vec3.atBottomCenterOf(abs));
		com.zacmods.vanillaplus.deathbox.DeathDrops.begin(player);
		helper.getLevel().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
				helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, new ItemStack(Items.EMERALD)));
		com.zacmods.vanillaplus.deathbox.DeathDrops.finish();
		com.zacmods.vanillaplus.deathbox.DeathDrops.release();
		check(helper, emeraldsNear(helper, abs) == 1, "the held-back emerald should be back in the world");
		helper.succeed();
	}

	private static int emeraldsNear(GameTestHelper helper, BlockPos abs) {
		return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				new net.minecraft.world.phys.AABB(abs).inflate(8), e -> e.getItem().is(Items.EMERALD)).size();
	}

	@GameTest(structure = ARENA, maxTicks = 100)
	public void deathBoxKeepsItemsUntilTheOwnerOpensIt(GameTestHelper helper) {
		ServerPlayer player = player(helper, "BoxTest");
		BlockPos spot = new BlockPos(1, 1, 1);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(spot)));
		player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
		player.experienceLevel = 10;
		// Fabric's FakePlayer ignores damage, so run the death itself.
		player.die(helper.getLevel().damageSources().generic());
		helper.runAfterDelay(5, () -> {
			helper.assertBlockPresent(DeathBoxes.BLOCK, spot);
			check(helper, !dropped(helper, Items.DIAMOND), "should not drop: " + Items.DIAMOND);
			BlockPos abs = helper.absolutePos(spot);
			helper.getLevel().getBlockState(abs).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
		});
		helper.runAfterDelay(15, () -> {
			helper.assertBlockNotPresent(DeathBoxes.BLOCK, spot);
			check(helper, dropped(helper, Items.DIAMOND), "nothing dropped: " + Items.DIAMOND);
			helper.succeed();
		});
	}

	@GameTest(structure = ARENA)
	public void sneakRightClickPutsADogOnStay(GameTestHelper helper) {
		Wolf dog = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
		ServerPlayer owner = player(helper, "PetTest");
		dog.tame(owner);
		owner.setShiftKeyDown(true);
		Pets.onInteract(owner, helper.getLevel(), InteractionHand.MAIN_HAND, dog);
		check(helper, Pets.isStaying(dog) && dog.isOrderedToSit(), "dog should be on Stay");
		owner.setShiftKeyDown(false);
		Pets.onInteract(owner, helper.getLevel(), InteractionHand.MAIN_HAND, dog);
		check(helper, !Pets.isStaying(dog), "a plain right-click should end Stay");
		helper.succeed();
	}

	@GameTest(structure = ARENA, maxTicks = 300)
	public void sittingDogGuardsItsSpot(GameTestHelper helper) {
		Wolf dog = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
		dog.tame(player(helper, "GuardTest"));
		dog.setOrderedToSit(true);
		dog.setInSittingPose(true);
		Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(5, 1, 5));
		helper.succeedWhen(() -> check(helper, spider.getHealth() < spider.getMaxHealth() || !spider.isAlive(), "the sitting dog hasn't attacked the spider yet"));
	}

	@GameTest(structure = ARENA, maxTicks = 200)
	public void catChasesCreepers(GameTestHelper helper) {
		Cat cat = helper.spawn(EntityType.CAT, new BlockPos(1, 1, 1));
		cat.tame(player(helper, "CatTest"));
		cat.setOrderedToSit(true);
		cat.setInSittingPose(true);
		Vec3 start = cat.position();
		helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(6, 1, 6));
		helper.succeedWhen(() -> check(helper, cat.position().distanceTo(start) > 1.5, "the cat hasn't gone after the creeper"));
	}

	@GameTest(structure = ARENA)
	public void lumberjackFellsTheWholeTree(GameTestHelper helper) {
		BlockPos[] logs = {new BlockPos(5, 1, 5), new BlockPos(5, 2, 5), new BlockPos(5, 3, 5), new BlockPos(6, 4, 5), new BlockPos(5, 4, 6)};
		for (BlockPos pos : logs) {
			helper.setBlock(pos, Blocks.OAK_LOG);
		}
		ServerPlayer player = player(helper, "LumberTest");
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 1, 3))));
		player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.IRON_AXE, ModEnchantments.LUMBERJACK, 1));
		player.gameMode.destroyBlock(helper.absolutePos(logs[0]));
		helper.succeedWhen(() -> {
			for (BlockPos pos : logs) {
				helper.assertBlockNotPresent(Blocks.OAK_LOG, pos);
			}
		});
	}

	@GameTest(structure = ARENA)
	public void areaMinerTwoIsThreeTallFiveWide(GameTestHelper helper) {
		for (int x = 0; x < 7; x++) {
			for (int y = 1; y < 6; y++) {
				helper.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
			}
		}
		ServerPlayer player = player(helper, "AreaTwoTest");
		BlockPos center = helper.absolutePos(new BlockPos(3, 3, 5));
		standFacing(helper, player, new BlockPos(3, 3, 5), 2.0);
		player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_PICKAXE, ModEnchantments.AREA_MINER, 2));
		player.gameMode.destroyBlock(center);
		helper.succeedWhen(() -> {
			for (int x = 0; x < 7; x++) {
				for (int y = 1; y < 6; y++) {
					boolean inArea = x >= 1 && x <= 5 && y >= 2 && y <= 4; // 5 wide (x 1-5), 3 tall (y 2-4)
					if (inArea) {
						helper.assertBlockNotPresent(Blocks.STONE, new BlockPos(x, y, 5));
					} else {
						helper.assertBlockPresent(Blocks.STONE, new BlockPos(x, y, 5));
					}
				}
			}
		});
	}

	@GameTest(structure = ARENA)
	public void blastFurnaceMakesGlass(GameTestHelper helper) {
		var key = VanillaPlus.id("glass_from_blasting");
		check(helper, helper.getLevel().getServer().getRecipeManager().byKey(key).isPresent(), "the blast furnace glass recipe didn't load");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void stayIsSentToPlayers(GameTestHelper helper) {
		Wolf dog = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
		ServerPlayer owner = player(helper, "StaySyncTest");
		dog.tame(owner);
		Pets.setStay(dog, true);
		check(helper, Pets.isStayingForDisplay(dog), "the Stay pose flag wasn't set");
		Pets.setStay(dog, false);
		check(helper, !Pets.isStayingForDisplay(dog), "the Stay pose flag wasn't cleared");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void frogLegsAddsJumpBoost(GameTestHelper helper) {
		ServerPlayer player = player(helper, "FrogTest");
		float before = player.getJumpBoostPower();
		player.setItemSlot(EquipmentSlot.LEGS, enchanted(helper, Items.IRON_LEGGINGS, ModEnchantments.FROG_LEGS, 2));
		float added = player.getJumpBoostPower() - before;
		check(helper, Math.abs(added - 0.2F) < 0.001F, "Frog Legs II should add 0.2 jump power, added " + added);
		player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
		check(helper, player.getJumpBoostPower() == before, "jump boost should go when the leggings come off");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void xpRepairFixesMendingItems(GameTestHelper helper) {
		ServerPlayer player = player(helper, "RepairTest");
		ItemStack pick = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.MENDING, 1);
		pick.setDamageValue(100);
		ItemStack plain = new ItemStack(Items.IRON_SWORD); // no Mending: left alone
		plain.setDamageValue(50);
		player.setItemInHand(InteractionHand.MAIN_HAND, pick);
		player.setItemInHand(InteractionHand.OFF_HAND, plain);
		player.giveExperienceLevels(10); // 160 points
		int spent = XpRepair.repair(player);
		check(helper, pick.getDamageValue() == 0, "pickaxe should be fully repaired, damage left " + pick.getDamageValue());
		check(helper, spent == 50, "100 durability should cost 50 points, cost " + spent);
		check(helper, plain.getDamageValue() == 50, "the sword without Mending should be untouched");
		check(helper, com.zacmods.vanillaplus.Experience.total(player) == 110, "player should have 110 points left, has " + com.zacmods.vanillaplus.Experience.total(player));
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void bucketsAndSoupsStack(GameTestHelper helper) {
		for (Item item : new Item[] {Items.WATER_BUCKET, Items.LAVA_BUCKET, Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW}) {
			check(helper, new ItemStack(item).getMaxStackSize() == 16, item + " should stack to 16");
		}
		ServerPlayer player = player(helper, "BucketTest");
		ItemStack water = new ItemStack(Items.WATER_BUCKET, 3);
		ItemStack left = net.minecraft.world.item.BucketItem.getEmptySuccessItem(water, player);
		check(helper, left.is(Items.WATER_BUCKET) && left.getCount() == 2, "pouring one from a stack of 3 should leave 2 water buckets, left " + left);
		check(helper, player.getInventory().countItem(Items.BUCKET) == 1, "pouring should give back one empty bucket");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void eatingOneStewKeepsTheRest(GameTestHelper helper) {
		for (Item item : new Item[] {Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW}) {
			ServerPlayer player = player(helper, "StewTest");
			ItemStack left = new ItemStack(item, 3).finishUsingItem(helper.getLevel(), player);
			check(helper, left.is(item) && left.getCount() == 2, "eating one " + item + " from a stack of 3 should leave 2, left " + left);
			check(helper, player.getInventory().countItem(Items.BOWL) == 1, "eating " + item + " should give back one bowl");
		}
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void furnaceTakesOneLavaBucketAtATime(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, Blocks.FURNACE);
		if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity furnace)) {
			throw new net.minecraft.gametest.framework.GameTestAssertException("no furnace");
		}
		int fuel = 1; // the fuel slot
		check(helper, furnace.canPlaceItem(fuel, new ItemStack(Items.LAVA_BUCKET)), "an empty fuel slot should take a lava bucket");
		furnace.setItem(fuel, new ItemStack(Items.LAVA_BUCKET));
		check(helper, !furnace.canPlaceItem(fuel, new ItemStack(Items.LAVA_BUCKET)), "a second lava bucket should be refused");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void switchedOffEnchantmentDoesNothing(GameTestHelper helper) {
		ItemStack boots = enchanted(helper, Items.IRON_BOOTS, Enchantments.FROST_WALKER, 2);
		var frostWalker = Enchantments.FROST_WALKER;
		java.util.List<String> off = com.zacmods.vanillaplus.VanillaPlusConfig.get().disabledEnchantments;
		off.add("minecraft:frost_walker");
		int whileOff;
		try {
			whileOff = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(frostWalker, boots);
		} finally {
			off.remove("minecraft:frost_walker");
		}
		check(helper, whileOff == 0, "a switched-off enchantment should count as level 0, was " + whileOff);
		check(helper, net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(frostWalker, boots) == 2, "switching it back on should restore level II");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void switchedOffEnchantmentLeavesLootAndTrades(GameTestHelper helper) {
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		var mending = Enchantments.MENDING;
		net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(java.util.Map.of(mending, 1), book);
		java.util.List<String> off = com.zacmods.vanillaplus.VanillaPlusConfig.get().disabledEnchantments;
		off.add("minecraft:mending");
		ItemStack cleaned;
		try {
			cleaned = com.zacmods.vanillaplus.feature.EnchantmentSwitches.clean(book, helper.getLevel().getRandom(), Enchantment::isTradeable);
		} finally {
			off.remove("minecraft:mending");
		}
		var stored = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(cleaned);
		check(helper, !stored.isEmpty() && !stored.containsKey(mending), "the Mending book should have been given another enchantment, got " + stored);
		helper.succeed();
	}

	@GameTest(structure = ARENA, maxTicks = 400)
	public void leavesFallFastOnceTheLogIsGone(GameTestHelper helper) {
		BlockPos log = new BlockPos(5, 1, 5);
		helper.setBlock(log, Blocks.OAK_LOG);
		BlockPos[] leaves = {log.above(), log.north(), log.south(), log.east(), log.west(), log.above().north(), log.above(2)};
		for (BlockPos pos : leaves) {
			helper.setBlock(pos, Blocks.OAK_LEAVES);
		}
		helper.runAfterDelay(10, () -> helper.setBlock(log, Blocks.AIR));
		// Vanilla would take minutes; allow 10 seconds after the log goes.
		helper.succeedWhen(() -> {
			check(helper, helper.getTick() > 10, "log not removed yet");
			for (BlockPos pos : leaves) {
				helper.assertBlockNotPresent(Blocks.OAK_LEAVES, pos);
			}
		});
	}


	@GameTest(structure = ARENA)
	public void doubleDoorsOpenTogether(GameTestHelper helper) {
		var lower = net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
		var upper = net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;
		var left = net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT;
		var right = net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT;
		var door = Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.NORTH);
		BlockPos a = new BlockPos(4, 1, 4);
		BlockPos b = a.east();
		helper.setBlock(a, door.setValue(net.minecraft.world.level.block.DoorBlock.HINGE, left).setValue(net.minecraft.world.level.block.DoorBlock.HALF, lower));
		helper.setBlock(a.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HINGE, left).setValue(net.minecraft.world.level.block.DoorBlock.HALF, upper));
		helper.setBlock(b, door.setValue(net.minecraft.world.level.block.DoorBlock.HINGE, right).setValue(net.minecraft.world.level.block.DoorBlock.HALF, lower));
		helper.setBlock(b.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HINGE, right).setValue(net.minecraft.world.level.block.DoorBlock.HALF, upper));
		ServerPlayer player = player(helper, "DoorTest");
		BlockPos abs = helper.absolutePos(a);
		helper.getLevel().getBlockState(abs).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false));
		check(helper, helper.getBlockState(a).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), "the clicked door should open");
		check(helper, helper.getBlockState(b).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), "its partner should open too");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void saddlesAndDiscsStack(GameTestHelper helper) {
		for (Item item : new Item[] {Items.SADDLE, Items.MUSIC_DISC_CAT, Items.MUSIC_DISC_PIGSTEP}) {
			check(helper, new ItemStack(item).getMaxStackSize() == 16, item + " should stack to 16");
		}
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void nightVisionHelmetGivesNightVision(GameTestHelper helper) {
		ServerPlayer player = player(helper, "NightTest");
		player.setItemSlot(EquipmentSlot.HEAD, enchanted(helper, Items.IRON_HELMET, ModEnchantments.NIGHT_VISION, 1));
		com.zacmods.vanillaplus.feature.NightVision.tick(player);
		check(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "wearing the helmet should give Night Vision");
		player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		com.zacmods.vanillaplus.feature.NightVision.tick(player);
		check(helper, !player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "taking it off should take Night Vision away");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void trashSlotDeletesAndGivesBack(GameTestHelper helper) {
		ServerPlayer player = player(helper, "TrashTest");
		player.containerMenu.setCarried(new ItemStack(Items.DIRT, 32));
		com.zacmods.vanillaplus.feature.TrashSlot.onClick(player);
		check(helper, player.containerMenu.getCarried().isEmpty(), "the held item should be gone");
		com.zacmods.vanillaplus.feature.TrashSlot.onClick(player);
		ItemStack back = player.containerMenu.getCarried();
		check(helper, back.is(Items.DIRT) && back.getCount() == 32, "clicking again with an empty hand should give it back, got " + back);
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void uncraftingRecipesLoad(GameTestHelper helper) {
		for (String name : new String[] {"quartz_block", "amethyst_block", "glowstone", "wool", "prismarine_bricks"}) {
			var key = VanillaPlus.id("uncraft/" + name);
			check(helper, helper.getLevel().getServer().getRecipeManager().byKey(key).isPresent(), "uncrafting recipe " + name + " didn't load");
		}
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void farmlandIsNotTrampled(GameTestHelper helper) {
		BlockPos farm = new BlockPos(3, 0, 3);
		helper.setBlock(farm, Blocks.FARMLAND);
		var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, farm.above());
		BlockPos abs = helper.absolutePos(farm);
		Blocks.FARMLAND.fallOn(helper.getLevel(), helper.getLevel().getBlockState(abs), abs, zombie, 3.0F);
		helper.assertBlockPresent(Blocks.FARMLAND, farm);
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void someSheepSpawnRainbow(GameTestHelper helper) {
		var config = com.zacmods.vanillaplus.VanillaPlusConfig.get();
		int usual = config.rainbowSheepPercent;
		check(helper, usual == 1, "1 in 100 sheep should be rainbow by default, not " + usual);
		try {
			// At the usual 1%, 400 sheep have none at all about once in 56 tries. At 10% luck can't fail this.
			config.rainbowSheepPercent = 10;
			int rainbow = countRainbowSheep(helper);
			check(helper, rainbow >= 10 && rainbow <= 90, "about 40 of 400 sheep should be rainbow at 10%; got " + rainbow);
			config.rainbowSheepPercent = 0;
			rainbow = countRainbowSheep(helper);
			check(helper, rainbow == 0, "no sheep should be rainbow when it's off; got " + rainbow);
		} finally {
			config.rainbowSheepPercent = usual;
		}
		helper.succeed();
	}

	/** Spawns 400 sheep, counts the rainbow ones and takes them all away again. */
	private static int countRainbowSheep(GameTestHelper helper) {
		int rainbow = 0;
		for (int i = 0; i < 400; i++) {
			var sheep = EntityType.SHEEP.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(1 + i % 10, 1, 1 + i / 40)), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
			if (sheep.hasCustomName() && "jeb_".equals(sheep.getCustomName().getString())) {
				rainbow++;
			}
			sheep.discard();
		}
		return rainbow;
	}

	@GameTest(structure = ARENA, maxTicks = 600)
	public void catComesBackAfterChasingWithoutCrashing(GameTestHelper helper) {
		Cat cat = helper.spawn(EntityType.CAT, new BlockPos(2, 1, 2));
		cat.tame(player(helper, "CatReturnTest"));
		cat.setOrderedToSit(true);
		cat.setInSittingPose(true);
		var creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(7, 1, 7));
		// Once the cat is on its way, take the creeper away, so the cat walks back and finishes its goal.
		helper.runAfterDelay(60, creeper::discard);
		helper.runAtTickTime(400, () -> {
			check(helper, cat.isAlive(), "the cat should still be fine");
			check(helper, cat.isOrderedToSit(), "the cat should be back on Sit");
			helper.succeed();
		});
	}

	@GameTest(structure = ARENA, maxTicks = 800)
	public void creepersRunFromGuardingCats(GameTestHelper helper) {
		BlockPos home = new BlockPos(2, 1, 2);
		for (int i = 0; i < 3; i++) {
			Cat cat = helper.spawn(EntityType.CAT, home.east(i));
			cat.tame(player(helper, "CatsTest" + i));
			cat.setOrderedToSit(true);
			cat.setInSittingPose(true);
		}
		var creeper = helper.spawn(EntityType.CREEPER, new BlockPos(7, 1, 7));
		Vec3 homeAbs = Vec3.atCenterOf(helper.absolutePos(home));
		double start = creeper.position().distanceTo(homeAbs);
		helper.succeedWhen(() -> check(helper, creeper.position().distanceTo(homeAbs) > start + 4.0,
				"the creeper should be driven away from the cats' spot (started " + start + " away, now " + creeper.position().distanceTo(homeAbs) + ")"));
	}

	private static Wolf sittingDog(GameTestHelper helper, String owner) {
		Wolf dog = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
		dog.tame(player(helper, owner));
		dog.setOrderedToSit(true);
		dog.setInSittingPose(true);
		return dog;
	}

	@GameTest(structure = ARENA)
	public void standingUpEndsStay(GameTestHelper helper) {
		Wolf dog = sittingDog(helper, "StayHitTest");
		Pets.setStay(dog, true);
		dog.hurt(helper.getLevel().damageSources().generic(), 1.0F);
		check(helper, !dog.isOrderedToSit(), "vanilla should stand a dog up when it's hit");
		check(helper, !Pets.isStaying(dog) && !Pets.isStayingForDisplay(dog), "a dog that was hit should no longer be on Stay");
		Cat cat = helper.spawn(EntityType.CAT, new BlockPos(5, 1, 5));
		cat.tame(player(helper, "StayCatTest"));
		Pets.setStay(cat, true);
		cat.setOrderedToSit(false);
		check(helper, !Pets.isStaying(cat) && !cat.isLying(), "a cat told to stand should no longer be on Stay");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void petsLoadingAgainGetNoExtraGoals(GameTestHelper helper) {
		Wolf dog = sittingDog(helper, "ReloadTest");
		Cat cat = helper.spawn(EntityType.CAT, new BlockPos(5, 1, 5));
		for (var pet : java.util.List.of(dog, cat)) {
			var goals = ((com.zacmods.vanillaplus.mixin.MobAccessor) pet).zacs_vanillaplus$goalSelector();
			long ours = goals.getAvailableGoals().stream().filter(goal -> goal.getGoal().getClass().getName().startsWith("com.zacmods.vanillaplus.")).count();
			check(helper, ours == 2, "a pet should have 2 of the mod's goals, has " + ours);
			int before = goals.getAvailableGoals().size();
			Pets.onLoad(pet, helper.getLevel());
			check(helper, goals.getAvailableGoals().size() == before, "loading again shouldn't add goals");
		}
		helper.succeed();
	}

	@GameTest(structure = ARENA, maxTicks = 500)
	public void badlyHurtDogRestsInsteadOfGuarding(GameTestHelper helper) {
		Wolf dog = sittingDog(helper, "WeakGuardTest");
		dog.setInvulnerable(true); // mobs from the tests next door could get at it
		dog.setHealth(4.0F);
		Vec3 spot = dog.position();
		Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(5, 1, 5));
		helper.runAtTickTime(100, () -> {
			check(helper, spider.getHealth() == spider.getMaxHealth(), "a badly hurt dog shouldn't attack");
			check(helper, dog.isInSittingPose() && dog.position().distanceTo(spot) < 1.0, "a badly hurt dog should stay sitting");
			dog.setHealth(dog.getMaxHealth());
		});
		helper.runAtTickTime(101, () -> helper.succeedWhen(() -> check(helper, spider.getHealth() < spider.getMaxHealth() || !spider.isAlive(),
				"the healed dog should guard again")));
	}

	@GameTest(structure = ARENA, maxTicks = 500)
	public void dogHurtWhileGuardingGoesBackToItsSpot(GameTestHelper helper) {
		Wolf dog = sittingDog(helper, "BreakOffTest");
		dog.setInvulnerable(true);
		Vec3 spot = dog.position();
		Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(9, 1, 9));
		helper.onEachTick(() -> spider.setHealth(spider.getMaxHealth())); // so the fight doesn't just end
		boolean[] hurt = {false};
		helper.onEachTick(() -> {
			if (!hurt[0] && dog.position().distanceTo(spot) > 3.0) {
				hurt[0] = true;
				dog.setHealth(4.0F);
				dog.setOrderedToSit(false); // what vanilla does when a dog is hit
			}
		});
		helper.succeedWhen(() -> {
			check(helper, hurt[0], "the dog hasn't left its spot yet");
			check(helper, dog.isOrderedToSit() && dog.isInSittingPose() && dog.position().distanceTo(spot) < 2.0, "the hurt dog should be sitting at its spot again");
		});
	}

	/** Stands in for Immortal Pet Collar, whose goal brings a badly hurt pet to its owner unless it's told to sit. */
	@GameTest(structure = ARENA, maxTicks = 500)
	public void moreImportantGoalCanCallADogOffGuard(GameTestHelper helper) {
		Wolf dog = sittingDog(helper, "CallOffTest");
		dog.setInvulnerable(true);
		Vec3 spot = dog.position();
		Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(9, 1, 9));
		helper.onEachTick(() -> spider.setHealth(spider.getMaxHealth())); // so the fight doesn't just end
		boolean[] hurt = {false};
		int[] ranFor = {0};
		var goal = new net.minecraft.world.entity.ai.goal.Goal() {
			@Override
			public boolean canUse() {
				return hurt[0] && !dog.isOrderedToSit();
			}

			@Override
			public boolean requiresUpdateEveryTick() {
				return true;
			}

			@Override
			public void tick() {
				ranFor[0]++;
			}
		};
		goal.setFlags(java.util.EnumSet.of(net.minecraft.world.entity.ai.goal.Goal.Flag.MOVE, net.minecraft.world.entity.ai.goal.Goal.Flag.LOOK));
		((com.zacmods.vanillaplus.mixin.MobAccessor) dog).zacs_vanillaplus$goalSelector().addGoal(0, goal);
		helper.onEachTick(() -> {
			if (!hurt[0] && dog.position().distanceTo(spot) > 3.0) {
				hurt[0] = true;
				dog.setHealth(4.0F);
				dog.setOrderedToSit(false); // what vanilla does when a dog is hit
			}
		});
		helper.succeedWhen(() -> {
			check(helper, ranFor[0] >= 60, "the other goal should keep running, ran for " + ranFor[0] + " ticks");
			check(helper, !dog.isOrderedToSit() && Pets.getHome(dog) == null, "the dog should have forgotten its guard spot");
		});
	}

	@GameTest(structure = ARENA, maxTicks = 300)
	public void petsHealOnTheirOwn(GameTestHelper helper) {
		Wolf dog = helper.spawn(EntityType.WOLF, new BlockPos(2, 1, 2));
		dog.tame(player(helper, "RegenTest"));
		dog.setInvulnerable(true); // mobs from the tests next door could get at it
		dog.setHealth(4.0F);
		Wolf stray = helper.spawn(EntityType.WOLF, new BlockPos(6, 1, 6)); // not a pet: doesn't heal
		stray.setHealth(4.0F);
		helper.runAtTickTime(250, () -> {
			check(helper, dog.getHealth() >= 5.0F, "the pet should have healed, health " + dog.getHealth());
			check(helper, stray.getHealth() <= 4.0F, "a wild wolf shouldn't heal, health " + stray.getHealth());
			helper.succeed();
		});
	}

	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos abs = helper.absolutePos(pos);
		helper.getLevel().getBlockState(abs).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
	}

	private static void placeDoor(GameTestHelper helper, net.minecraft.world.level.block.Block block, BlockPos pos, Direction facing, net.minecraft.world.level.block.state.properties.DoorHingeSide hinge) {
		var door = block.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, facing).setValue(net.minecraft.world.level.block.DoorBlock.HINGE, hinge);
		helper.setBlock(pos, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
		helper.setBlock(pos.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
	}

	/** The open panel's edges on the X axis, from 0 to 1 within its block. */
	private static double[] panelX(GameTestHelper helper, BlockPos pos) {
		BlockPos abs = helper.absolutePos(pos);
		var box = helper.getLevel().getBlockState(abs).getShape(helper.getLevel(), abs).bounds();
		return new double[] {box.minX, box.maxX};
	}

	@GameTest(structure = ARENA)
	public void doubleDoorsSwingApartFromTheMiddle(GameTestHelper helper) {
		var left = net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT;
		var right = net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT;
		BlockPos a = new BlockPos(4, 1, 4);
		placeDoor(helper, Blocks.OAK_DOOR, a, Direction.NORTH, left);
		placeDoor(helper, Blocks.SPRUCE_DOOR, a.east(), Direction.NORTH, right);
		click(helper, player(helper, "MiddleTest"), a);
		check(helper, helper.getBlockState(a.east()).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), "the mirror-image door should open too");
		// The hinges are on the outside, so the open doors rest against the outer edges.
		check(helper, panelX(helper, a)[1] < 0.25, "the left door should swing to the left edge, got " + java.util.Arrays.toString(panelX(helper, a)));
		check(helper, panelX(helper, a.east())[0] > 0.75, "the right door should swing to the right edge, got " + java.util.Arrays.toString(panelX(helper, a.east())));
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void onlyMirrorImageDoorsPairUp(GameTestHelper helper) {
		var left = net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT;
		var right = net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT;
		ServerPlayer player = player(helper, "LoneDoorTest");
		// Back to back.
		BlockPos a = new BlockPos(1, 1, 2);
		placeDoor(helper, Blocks.OAK_DOOR, a, Direction.NORTH, left);
		placeDoor(helper, Blocks.OAK_DOOR, a.north(), Direction.SOUTH, right);
		// Side by side but hinged on the same side.
		BlockPos b = new BlockPos(4, 1, 2);
		placeDoor(helper, Blocks.OAK_DOOR, b, Direction.NORTH, left);
		placeDoor(helper, Blocks.OAK_DOOR, b.east(), Direction.NORTH, left);
		// Side by side, hinges in the middle (they'd swing into each other).
		BlockPos c = new BlockPos(1, 1, 6);
		placeDoor(helper, Blocks.OAK_DOOR, c, Direction.NORTH, right);
		placeDoor(helper, Blocks.OAK_DOOR, c.east(), Direction.NORTH, left);
		// A corner.
		BlockPos d = new BlockPos(5, 1, 6);
		placeDoor(helper, Blocks.OAK_DOOR, d, Direction.NORTH, left);
		placeDoor(helper, Blocks.OAK_DOOR, d.east(), Direction.EAST, right);
		// A proper pair, but the partner is iron.
		BlockPos e = new BlockPos(1, 1, 8);
		placeDoor(helper, Blocks.OAK_DOOR, e, Direction.NORTH, left);
		placeDoor(helper, Blocks.IRON_DOOR, e.east(), Direction.NORTH, right);
		BlockPos[][] cases = {{a, a.north()}, {b, b.east()}, {c, c.east()}, {d, d.east()}, {e, e.east()}};
		String[] names = {"back-to-back", "same-hinge", "hinges-in-the-middle", "corner", "iron"};
		for (int i = 0; i < cases.length; i++) {
			click(helper, player, cases[i][0]);
			check(helper, helper.getBlockState(cases[i][0]).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), "the clicked " + names[i] + " door should open");
			check(helper, !helper.getBlockState(cases[i][1]).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), "the " + names[i] + " neighbor should stay shut");
		}
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void trapdoorsAndGatesOpenTogether(GameTestHelper helper) {
		var trapdoor = Blocks.OAK_TRAPDOOR.defaultBlockState();
		BlockPos t = new BlockPos(3, 1, 3);
		helper.setBlock(t, trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.EAST));
		helper.setBlock(t.east(), trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.WEST));
		var gate = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, Direction.NORTH);
		BlockPos g = new BlockPos(3, 1, 7);
		helper.setBlock(g, gate);
		helper.setBlock(g.east(), gate);
		ServerPlayer player = player(helper, "TrapdoorTest");
		click(helper, player, t);
		click(helper, player, g);
		check(helper, helper.getBlockState(t.east()).getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN), "the facing trapdoor should open too");
		// Hinges on the outer edges: the open panels stand at the outside, leaving the middle clear.
		check(helper, panelX(helper, t)[1] < 0.25, "the left trapdoor should stand at its left edge, got " + java.util.Arrays.toString(panelX(helper, t)));
		check(helper, panelX(helper, t.east())[0] > 0.75, "the right trapdoor should stand at its right edge, got " + java.util.Arrays.toString(panelX(helper, t.east())));
		check(helper, helper.getBlockState(g.east()).getValue(net.minecraft.world.level.block.FenceGateBlock.OPEN), "the gate next to it should open too");
		check(helper, helper.getBlockState(g.east()).getValue(net.minecraft.world.level.block.FenceGateBlock.FACING)
				== helper.getBlockState(g).getValue(net.minecraft.world.level.block.FenceGateBlock.FACING), "both gates should swing the same way");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void onlyMirrorImageTrapdoorsAndLinedUpGatesPairUp(GameTestHelper helper) {
		var trapdoor = Blocks.OAK_TRAPDOOR.defaultBlockState();
		ServerPlayer player = player(helper, "LoneTrapdoorTest");
		// Hinges meeting in the middle.
		BlockPos a = new BlockPos(1, 1, 1);
		helper.setBlock(a, trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.WEST));
		helper.setBlock(a.east(), trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.EAST));
		// Side by side facing the same way.
		BlockPos b = new BlockPos(5, 1, 1);
		helper.setBlock(b, trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.EAST));
		helper.setBlock(b.east(), trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.EAST));
		// At right angles.
		BlockPos c = new BlockPos(1, 1, 4);
		helper.setBlock(c, trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.EAST));
		helper.setBlock(c.east(), trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.NORTH));
		// Facing each other, but one on the ceiling.
		BlockPos d = new BlockPos(5, 1, 4);
		helper.setBlock(d, trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.EAST));
		helper.setBlock(d.east(), trapdoor.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.WEST).setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
		BlockPos[][] cases = {{a, a.east()}, {b, b.east()}, {c, c.east()}, {d, d.east()}};
		String[] names = {"hinges-in-the-middle", "same-facing", "right-angle", "different-height"};
		for (int i = 0; i < cases.length; i++) {
			click(helper, player, cases[i][0]);
			check(helper, helper.getBlockState(cases[i][0]).getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN), "the clicked " + names[i] + " trapdoor should open");
			check(helper, !helper.getBlockState(cases[i][1]).getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN), "the " + names[i] + " neighbor should stay shut");
		}
		// Fence gates side by side but not in a line (parallel rows) stay separate.
		var gate = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, Direction.NORTH);
		BlockPos g = new BlockPos(3, 1, 8);
		helper.setBlock(g, gate);
		helper.setBlock(g.north(), gate);
		click(helper, player, g);
		check(helper, !helper.getBlockState(g.north()).getValue(net.minecraft.world.level.block.FenceGateBlock.OPEN), "a gate in the next row should stay shut");
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void sleepingHealsHalfOfWhatsMissing(GameTestHelper helper) {
		ServerPlayer player = player(helper, "SleepTest");
		player.setHealth(4.0F);
		com.zacmods.vanillaplus.feature.SleepHealing.onNightSkipped(player);
		check(helper, Math.abs(player.getHealth() - 12.0F) < 0.01F, "4 of 20 health should become 12, got " + player.getHealth());
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void shearsHideAndShowItemFrames(GameTestHelper helper) {
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		net.minecraft.core.BlockPos wall = new net.minecraft.core.BlockPos(4, 1, 4);
		helper.setBlock(wall, net.minecraft.world.level.block.Blocks.STONE);
		net.minecraft.world.entity.decoration.ItemFrame frame = new net.minecraft.world.entity.decoration.ItemFrame(level, helper.absolutePos(wall.north()), net.minecraft.core.Direction.NORTH);
		level.addFreshEntity(frame);
		ServerPlayer player = player(helper, "FrameTest");
		player.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(new net.minecraft.core.BlockPos(4, 1, 1))));
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));

		java.util.function.Supplier<net.minecraft.world.InteractionResult> useShears = () -> com.zacmods.vanillaplus.VanillaPlus.onEntityInteract(player, level, net.minecraft.world.InteractionHand.MAIN_HAND, frame);

		check(helper, useShears.get() == net.minecraft.world.InteractionResult.SUCCESS && !frame.isInvisible(), "an empty frame shouldn't be hidden");
		check(helper, frame.getItem().isEmpty(), "shears shouldn't go into the frame unless sneaking");

		frame.setItem(new ItemStack(Items.DIAMOND));
		check(helper, useShears.get() == net.minecraft.world.InteractionResult.SUCCESS && frame.isInvisible(), "shears should hide a frame that holds something");
		check(helper, frame.getItem().is(Items.DIAMOND), "hiding the frame shouldn't touch its item");
		check(helper, useShears.get() == net.minecraft.world.InteractionResult.SUCCESS && !frame.isInvisible(), "shears again should show the frame");

		useShears.get();
		frame.setItem(ItemStack.EMPTY);
		check(helper, !frame.isInvisible(), "a frame hidden with shears should show again once emptied");

		frame.setItem(new ItemStack(Items.DIAMOND));
		player.setShiftKeyDown(true);
		check(helper, com.zacmods.vanillaplus.feature.FrameHiding.onInteract(player, level, net.minecraft.world.InteractionHand.MAIN_HAND, frame) == net.minecraft.world.InteractionResult.PASS,
				"sneaking with shears should leave the frame to vanilla");
		player.setShiftKeyDown(false);

		boolean wasOn = com.zacmods.vanillaplus.VanillaPlusConfig.get().shearsHideFrames;
		com.zacmods.vanillaplus.VanillaPlusConfig.get().shearsHideFrames = false;
		try {
			check(helper, useShears.get() != net.minecraft.world.InteractionResult.SUCCESS || !frame.isInvisible(), "with the setting off, shears shouldn't hide frames");
		} finally {
			com.zacmods.vanillaplus.VanillaPlusConfig.get().shearsHideFrames = wasOn;
		}
		helper.succeed();
	}

	@GameTest(structure = ARENA)
	public void hideMyArmorChoices(GameTestHelper helper) {
		ServerPlayer player = player(helper, "ArmorTest");
		ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
		ItemStack elytra = new ItemStack(Items.ELYTRA);
		ItemStack pumpkin = new ItemStack(Items.CARVED_PUMPKIN);
		try {
			check(helper, !com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, chestplate), "armor should show by default");

			com.zacmods.vanillaplus.feature.ArmorHiding.onRequest(player, com.zacmods.vanillaplus.VanillaPlusConfig.ArmorHiding.WHILE_INVISIBLE.ordinal());
			check(helper, !com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, chestplate), "While Invisible: armor should show while visible");
			player.setInvisible(true);
			check(helper, com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, chestplate), "While Invisible: armor should hide while invisible");
			player.setInvisible(false);

			com.zacmods.vanillaplus.feature.ArmorHiding.onRequest(player, com.zacmods.vanillaplus.VanillaPlusConfig.ArmorHiding.ALWAYS.ordinal());
			check(helper, com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, chestplate), "Always: armor should hide");
			check(helper, !com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, elytra), "an elytra should still show");
			check(helper, !com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, pumpkin), "a carved pumpkin should still show");

			com.zacmods.vanillaplus.feature.ArmorHiding.onRequest(player, 99);
			check(helper, !com.zacmods.vanillaplus.feature.ArmorHiding.hides(player, chestplate), "a bad choice from a player's game should count as Off");
		} finally {
			com.zacmods.vanillaplus.feature.ArmorHiding.set(player.getUUID(), com.zacmods.vanillaplus.VanillaPlusConfig.ArmorHiding.OFF);
		}
		helper.succeed();
	}
}
