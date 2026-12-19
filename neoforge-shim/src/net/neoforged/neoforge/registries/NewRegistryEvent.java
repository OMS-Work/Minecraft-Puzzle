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

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Fired before dynamic registries are created; mods create their own registries here. */
public class NewRegistryEvent extends Event implements IModBusEvent {

    private final List<Registry<?>> registries = new ArrayList<>();

    public <T> Registry<T> create(RegistryBuilder<T> builder) {
        Registry<T> registry = builder.create();
        registries.add(registry);
        return registry;
    }

    public <T> void register(Registry<T> registry) {
        registries.add(registry);
    }

    /** Publishes every created registry into the root registry. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void fill() {
        if (registries.isEmpty()) {
            return;
        }
        Field frozen = null;
        boolean previous = false;
        try {
            frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
            frozen.setAccessible(true);
            previous = frozen.getBoolean(BuiltInRegistries.REGISTRY);
            if (previous) {
                frozen.setBoolean(BuiltInRegistries.REGISTRY, false);
            }
        } catch (Throwable ignored) {
            frozen = null;
        }
        for (Registry<?> registry : registries) {
            try {
                Registry.register((Registry) BuiltInRegistries.REGISTRY, registry.key().location(), registry);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] could not register custom registry "
                        + registry.key().location() + ": " + failure);
            }
        }
        if (frozen != null) {
            try {
                frozen.setBoolean(BuiltInRegistries.REGISTRY, previous);
            } catch (Throwable ignored) {
            }
        }
        System.out.println("[Puzzle] new registries: " + registries.size() + " created " + registries.stream()
                .map(registry -> registry.key().location().toString())
                .collect(java.util.stream.Collectors.toList()));
    }

    public List<Registry<?>> registries() {
        return registries;
    }
}
