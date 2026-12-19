/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
