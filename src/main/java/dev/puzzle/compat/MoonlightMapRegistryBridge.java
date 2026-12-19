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
            }
        }
        throw new NoSuchFieldException(name);
    }
}
