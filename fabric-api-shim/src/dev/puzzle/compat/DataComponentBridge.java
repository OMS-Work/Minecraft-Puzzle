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

import java.util.function.Supplier;

/** Resolves NeoForge's supplier-based component accessors at runtime. */
public final class DataComponentBridge {

    private DataComponentBridge() {
    }

    private static final class Holder {
        static final Class<?> TYPE = resolve("net.minecraft.core.component.DataComponentType");
        static final Class<?> HOLDER = resolve("net.minecraft.core.component.DataComponentHolder");

        private static Class<?> resolve(String name) {
            try {
                return Class.forName(name, false, DataComponentCompat.class.getClassLoader());
            } catch (Throwable failure) {
                return null;
            }
        }
    }

    public static Object get(Object stack, Supplier<?> supplier) {
        return call(stack, supplier, "get", null, false);
    }

    public static Object getOrDefault(Object stack, Supplier<?> supplier, Object fallback) {
        return call(stack, supplier, "getOrDefault", fallback, false);
    }

    public static boolean has(Object stack, Supplier<?> supplier) {
        return Boolean.TRUE.equals(call(stack, supplier, "has", null, true));
    }

    private static Object call(Object stack, Supplier<?> supplier, String name, Object fallback, boolean bool) {
        try {
            Object type = supplier.get();
            if (Holder.HOLDER == null || Holder.TYPE == null) {
                return bool ? Boolean.FALSE : fallback;
            }
            java.lang.reflect.Method method = bool
                    ? Holder.HOLDER.getMethod(name, Holder.TYPE)
                    : Holder.HOLDER.getMethod(name, Holder.TYPE, Object.class);
            method.setAccessible(true);
            return bool ? method.invoke(stack, type) : method.invoke(stack, type, fallback);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] component bridge " + name + " failed: " + failure);
            return bool ? Boolean.FALSE : fallback;
        }
    }
}
