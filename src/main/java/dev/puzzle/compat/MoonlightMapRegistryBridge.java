/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Duplicate-tolerant register for Moonlight's MapRegistry. */
public final class MoonlightMapRegistryBridge {

    private MoonlightMapRegistryBridge() {
    }

    public static Object register(Object registry, Object id, Object value) {
        try {
            Map<?, ?> map = (Map<?, ?>) field(registry.getClass(), "map").get(registry);
            if (map == null) {
                throw new NoSuchFieldException("map is null");
            }
            if (map.containsKey(id)) {
                return map.get(id);
            }
            for (Method method : registry.getClass().getDeclaredMethods()) {
                if ("puzzle$original$register".equals(method.getName())
                        && method.getParameterCount() == 2) {
                    method.setAccessible(true);
                    return method.invoke(registry, id, value);
                }
            }
            return value;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] moonlight register bridge miss (falling back): " + failure);
            return value;
        }
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // walk up
            }
        }
        throw new NoSuchFieldException(name);
    }
}
