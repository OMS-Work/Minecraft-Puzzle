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
