package com.zacmods.vanillaplus.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

/** Finds the tests in VanillaPlusGameTests, for NeoForge and Forge to register. (Fabric finds them by itself.) */
public final class LoaderTests {
	public static final String MOD_ID = "zacs_vanillaplus_test";

	private LoaderTests() {
	}

	/** The names match the test_instance files that loader-tests.gradle writes. */
	public static void forEach(BiConsumer<ResourceLocation, Consumer<GameTestHelper>> register) {
		VanillaPlusGameTests tests = new VanillaPlusGameTests();
		for (Method method : VanillaPlusGameTests.class.getMethods()) {
			if (method.isAnnotationPresent(GameTest.class)) {
				register.accept(ResourceLocation.fromNamespaceAndPath(MOD_ID, method.getName().toLowerCase(Locale.ROOT)), helper -> run(tests, method, helper));
			}
		}
	}

	private static void run(VanillaPlusGameTests tests, Method method, GameTestHelper helper) {
		try {
			method.invoke(tests, helper);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException failure) {
				throw failure; // the game reads the reason from this
			}
			throw new RuntimeException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}
}
