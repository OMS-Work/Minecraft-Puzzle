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

import java.lang.reflect.Method;
import java.util.function.Function;
import java.util.function.Supplier;

/** Reflection-only bridge for Veil's DeferredRegister extension call. */
public final class VeilBridge {

    private VeilBridge() {
    }

    @SuppressWarnings("unchecked")
    public static Object register(Object registry, Object id, Object supplier) {
        try {
            Class<?> location = Class.forName("net.minecraft.resources.ResourceLocation", true,
                    registry.getClass().getClassLoader());
            Method method = registry.getClass().getMethod("register", location, Function.class);
            Function<Object, Object> factory = ignored -> ((Supplier<Object>) supplier).get();
            return method.invoke(registry, id, factory);
        } catch (Throwable failure) {
            throw new IllegalStateException("Veil deferred registration failed", failure);
        }
    }
}
