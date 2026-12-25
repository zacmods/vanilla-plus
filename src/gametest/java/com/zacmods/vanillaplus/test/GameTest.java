package com.zacmods.vanillaplus.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a test in VanillaPlusGameTests. AllTests hands them to the game. (The loaders each read the game's own annotation differently.) */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
	String structure();

	int maxTicks() default 20;
}
