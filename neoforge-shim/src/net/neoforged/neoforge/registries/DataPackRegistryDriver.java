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
package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import java.lang.reflect.Constructor;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.neoforged.fml.ModList;

/** Fires DataPackRegistryEvent.NewRegistry and injects the result into RegistryDataLoader. */
public final class DataPackRegistryDriver {

    private DataPackRegistryDriver() {
    }

    public static void fire() {
        DataPackRegistryEvent.NewRegistry.REGISTRATIONS.clear();
        int buses = 0;
        for (net.neoforged.fml.ModContainer container : ModList.get().getMods()) {
            try {
                container.getEventBus().post(new DataPackRegistryEvent.NewRegistry());
                buses++;
            } catch (Throwable failure) {
                System.out.println("[Puzzle] DataPackRegistryEvent failed for " + container.getModId() + ": " + failure);
            }
        }
        if (Boolean.getBoolean("puzzle.debug.datapack")) {
            for (Object registration : DataPackRegistryEvent.NewRegistry.REGISTRATIONS) {
                try {
                    java.lang.reflect.Field keyField = registration.getClass().getDeclaredField("key");
                    keyField.setAccessible(true);
                    System.out.println("[Puzzle] datapack registry: " + keyField.get(registration));
                } catch (Throwable ignored) {
                    System.out.println("[Puzzle] datapack registry: " + registration.getClass().getName());
                }
            }
        }
        System.out.println("[Puzzle] data pack registry event fired on " + buses + " bus(es), "
                + DataPackRegistryEvent.NewRegistry.REGISTRATIONS.size() + " registry registration(s)");
    }

    private static sun.misc.Unsafe unsafe() {
        try {
            java.lang.reflect.Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (sun.misc.Unsafe) field.get(null);
        } catch (Throwable failure) {
            return null;
        }
    }

    /** Replaces an immutable static list with a mutable copy that carries our entries. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void append(java.util.List<Object> additions, String... fields) {
        sun.misc.Unsafe unsafe = unsafe();
        if (unsafe == null) {
            return;
        }
        for (String name : fields) {
            try {
                java.lang.reflect.Field field = RegistryDataLoader.class.getField(name);
                List current = (List) field.get(null);
                List copy = new java.util.ArrayList(current);
                copy.addAll(additions);
                Object base = unsafe.staticFieldBase(field);
                long offset = unsafe.staticFieldOffset(field);
                unsafe.putObject(base, offset, copy);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] failed to replace RegistryDataLoader." + name + ": " + failure);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void inject() {
        List<DataPackRegistryEvent.NewRegistry.Entry<?>> registrations =
                DataPackRegistryEvent.NewRegistry.REGISTRATIONS;
        if (registrations.isEmpty() && dev.puzzle.compat.DynamicRegistriesBridge.captured().isEmpty()) {
            return;
        }
        int injected = 0;
        try {
            Class<?> dataType = Class.forName("net.minecraft.resources.RegistryDataLoader$RegistryData", true,
                    RegistryDataLoader.class.getClassLoader());
            Constructor<?> constructor = dataType.getDeclaredConstructor(ResourceKey.class, Codec.class, boolean.class);
            constructor.setAccessible(true);
            List<Object> worldgen = new java.util.ArrayList<>();
            List<Object> synced = new java.util.ArrayList<>();
            java.util.Set<String> seenKeys = new java.util.HashSet<>();
            for (DataPackRegistryEvent.NewRegistry.Entry<?> entry : registrations) {
                String key = String.valueOf(entry.key());
                if (!seenKeys.add(key)) {
                    continue;
                }
                Object data = constructor.newInstance(entry.key(), entry.codec(), false);
                worldgen.add(data);
                if (entry.synced()) {
                    synced.add(data);
                }
                injected++;
            }
            for (Object data : dev.puzzle.compat.DynamicRegistriesBridge.captured()) {
                boolean isSynced = false;
                try {
                    java.lang.reflect.Method syncedMethod = data.getClass().getMethod("synced");
                    isSynced = (boolean) syncedMethod.invoke(data);
                } catch (Throwable ignored) {
                    // RegistryData without an accessor: treat as worldgen only.
                }
                worldgen.add(data);
                if (isSynced) {
                    synced.add(data);
                }
                injected++;
            }
            if (!worldgen.isEmpty()) {
                append(worldgen, "WORLDGEN_REGISTRIES");
            }
            if (!synced.isEmpty()) {
                append(synced, "SYNCHRONIZED_REGISTRIES");
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] failed to inject data pack registries: " + failure);
        }
        System.out.println("[Puzzle] injected " + injected + " data pack registry(ies)");
    }
}
