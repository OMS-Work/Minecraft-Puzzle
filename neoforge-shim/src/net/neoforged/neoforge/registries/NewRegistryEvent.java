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
