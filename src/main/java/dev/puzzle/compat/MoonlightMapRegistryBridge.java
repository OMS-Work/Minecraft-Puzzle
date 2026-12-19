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
