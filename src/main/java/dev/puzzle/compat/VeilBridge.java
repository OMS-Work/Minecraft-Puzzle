/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
