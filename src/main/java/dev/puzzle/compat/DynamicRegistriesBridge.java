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
import java.util.Collection;
import java.util.List;

/** Reuses the first registration when a dynamic registry is registered twice. */
public final class DynamicRegistriesBridge {

    private static final List<Object> CAPTURED = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Dynamic registry data registered by Fabric mods, for injection into RegistryDataLoader. */
    public static List<Object> captured() {
        return CAPTURED;
    }

    private DynamicRegistriesBridge() {
    }

    @SuppressWarnings("unchecked")
    public static Object register(Object key, Object codec) {
        try {
            // Must resolve through the game loader: the fabric-registry-sync module classes live in the game loader's path, not on Puzzle's own (parent) classpath.
            ClassLoader gameLoader = dev.puzzle.api.Puzzle.getLoader().gameClassLoader();
            Class<?> type = Class.forName(
                    "net.fabricmc.fabric.impl.registry.sync.DynamicRegistriesImpl", false,
                    gameLoader != null ? gameLoader : DynamicRegistriesBridge.class.getClassLoader());
            Field keysField = field(type, "DYNAMIC_REGISTRY_KEYS");
            keysField.setAccessible(true);
            Collection<Object> keys = (Collection<Object>) keysField.get(null);
            if (keys.contains(key)) {
                Field listField = field(type, "DYNAMIC_REGISTRIES");
                List<Object> registries = (List<Object>) listField.get(null);
                for (Object data : registries) {
                    if (key.equals(data.getClass().getMethod("key").invoke(data))) {
                        if (!CAPTURED.contains(data)) {
                            CAPTURED.add(data);
                        }
                        return data;
                    }
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                if ("puzzle$original$register".equals(method.getName())) {
                    method.setAccessible(true);
                    Object data = method.invoke(null, key, codec);
                    if (data != null && !CAPTURED.contains(data)) {
                        CAPTURED.add(data);
                    }
                    return data;
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                if ("register".equals(method.getName()) && method.getParameterCount() == 2
                        && java.lang.reflect.Modifier.isStatic(method.getModifiers())) {
                    method.setAccessible(true);
                    return method.invoke(null, key, codec);
                }
            }
            System.out.println("[Puzzle] dynamic registry bridge: no register method on " + type);
            return null;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] dynamic registry registration failed: " + failure);
            return null;
        }
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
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
