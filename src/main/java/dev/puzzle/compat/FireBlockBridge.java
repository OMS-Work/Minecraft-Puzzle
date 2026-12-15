/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Builds Fabric's flammable entry from vanilla FireBlock odds. */
public final class FireBlockBridge {

    private FireBlockBridge() {
    }

    /** Fabric's FireBlockHooks.callSetFlammable equivalent (NeoForge exposes this via its patch). */
    public static void setFlammable(Object fireBlock, Object block, int encouragement, int flammability) {
        try {
            Class<?> fireBlockClass = Class.forName("net.minecraft.world.level.block.FireBlock", true,
                    Thread.currentThread().getContextClassLoader());
            java.lang.reflect.Method method = fireBlockClass.getDeclaredMethod("setFlammable",
                    Class.forName("net.minecraft.world.level.block.Block", true,
                            Thread.currentThread().getContextClassLoader()),
                    int.class, int.class);
            method.setAccessible(true);
            method.invoke(null, block, encouragement, flammability);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Vanilla has no such hook; flammable odds stay unset, which is cosmetic only.
        }
    }

    public static Object entry(Object fireBlock, Object state) {
        try {
            Class<?> type = fireBlock.getClass();
            Method burn = type.getDeclaredMethod("getBurnOdds",
                    Class.forName("net.minecraft.world.level.block.state.BlockState", false,
                            type.getClassLoader()));
            burn.setAccessible(true);
            Method ignite = type.getDeclaredMethod("getIgniteOdds",
                    Class.forName("net.minecraft.world.level.block.state.BlockState", false,
                            type.getClassLoader()));
            ignite.setAccessible(true);
            Class<?> entry = Class.forName("net.fabricmc.fabric.api.registry.FlammableBlockRegistry$Entry",
                    false, type.getClassLoader());
            Constructor<?> constructor = entry.getConstructor(int.class, int.class);
            return constructor.newInstance(ignite.invoke(fireBlock, state), burn.invoke(fireBlock, state));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] flammable entry failed: " + failure);
            return null;
        }
    }
}
