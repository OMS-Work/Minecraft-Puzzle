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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Repairs command argument type registration. */
public final class ArgumentTypeCompat {

    private ArgumentTypeCompat() {
    }

    private static Class<?> infosType(Object info) throws ClassNotFoundException {
        ClassLoader loader = info.getClass().getClassLoader();
        return Class.forName("net.minecraft.commands.synchronization.ArgumentTypeInfos", false, loader);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> byClass(Class<?> infos) throws ReflectiveOperationException {
        Field field = infos.getDeclaredField("BY_CLASS");
        field.setAccessible(true);
        return (Map<Object, Object>) field.get(null);
    }

    public static Object registerByClass(Object clazz, Object info) {
        try {
            byClass(infosType(info)).put(clazz, info);
        } catch (ReflectiveOperationException failure) {
            System.out.println("[Puzzle] argument type class mapping failed: " + failure);
        }
        return info;
    }

    /** Registers any class-mapped argument info missing from the command argument registry. */
    public static void repair() {
        try {
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            Class<?> infosClass = Class.forName("net.minecraft.commands.synchronization.ArgumentTypeInfos",
                    false, loader);
            // Iterate in a deterministic order so the server and the client assign the same registry ids to the same repaired argument types.
            List<Map.Entry<Object, Object>> entries = new ArrayList<>(byClass(infosClass).entrySet());
            entries.sort(Comparator.comparing(entry -> ((Class<?>) entry.getKey()).getName()));
            if (entries.isEmpty()) {
                return;
            }
            Class<?> registries = Class.forName("net.minecraft.core.registries.BuiltInRegistries", false, loader);
            Object registry = registries.getField("COMMAND_ARGUMENT_TYPE").get(null);
            Method getId = registry.getClass().getMethod("getId", Object.class);
            Class<?> registryKeyType = Class.forName("net.minecraft.resources.ResourceKey", false, loader);
            Class<?> registriesType = Class.forName("net.minecraft.core.registries.Registries", false, loader);
            Object commandArgumentKey = registriesType.getField("COMMAND_ARGUMENT_TYPE").get(null);
            Class<?> resourceLocation = Class.forName("net.minecraft.resources.ResourceLocation", false, loader);
            Method fromNamespaceAndPath = resourceLocation.getMethod("fromNamespaceAndPath",
                    String.class, String.class);
            Method create = registryKeyType.getMethod("create", registryKeyType, resourceLocation);
            int fixed = 0;
            int index = 0;
            for (Map.Entry<Object, Object> entry : entries) {
                Object info = entry.getValue();
                if ((int) getId.invoke(registry, info) >= 0) {
                    continue;
                }
                Object id = fromNamespaceAndPath.invoke(null, "puzzle", "late_arg_" + (index++));
                Object key = create.invoke(null, commandArgumentKey, id);
                LateRegistryBridge.late(registry, key, info);
                fixed++;
            }
            if (fixed > 0) {
                System.out.println("[Puzzle] repaired " + fixed + " command argument type registration(s)");
            }
        } catch (ReflectiveOperationException | LinkageError failure) {
            System.out.println("[Puzzle] command argument type repair failed: " + failure);
        }
    }
}
