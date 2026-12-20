/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
