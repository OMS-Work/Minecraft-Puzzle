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

import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Fired once per registry while the game bootstraps, so mods (and registrate, which the whole Create ecosystem rides on) can register their entries from here. */
public class RegisterEvent extends Event implements IModBusEvent {

    private final ResourceKey<? extends Registry<?>> registryKey;
    private final Registry<?> registry;

    RegisterEvent(ResourceKey<? extends Registry<?>> registryKey, Registry<?> registry) {
        this.registryKey = registryKey;
        this.registry = registry;
    }

    public ResourceKey<? extends Registry<?>> getRegistryKey() {
        return registryKey;
    }

    public Registry<?> getRegistry() {
        return registry;
    }

    @SuppressWarnings("unchecked")
    public <T> Registry<T> getRegistry(ResourceKey<? extends Registry<T>> key) {
        if (!key.equals(registryKey)) {
            throw new IllegalStateException("Cannot get registry " + key + " from the event for " + registryKey);
        }
        return (Registry<T>) registry;
    }

    public <T> void register(ResourceKey<? extends Registry<T>> key, ResourceLocation id, Supplier<T> supplier) {
        register(key, helper -> helper.register(id, supplier.get()));
    }

    @SuppressWarnings("unchecked")
    public <T> void register(ResourceKey<? extends Registry<T>> key, Consumer<RegisterHelper<T>> consumer) {
        // Registrate hands every registration to every registry event and relies on its own row filter, which occasionally hands us a mismatched entry.
        if (key == null || registryKey == null || !key.location().equals(registryKey.location())) {
            // Registrate can hand a registration to the wrong event. Rather than dropping it, send it to the registry it actually asked for; the registries are all still writable here.
            Registry<?> requested = key == null ? null
                    : (Registry<?>) net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(key.location());
            if (requested == null) {
                return;
            }
            RegisterEventDriver.defer(key.location(),
                    () -> consumer.accept(new Helper<>((Registry<T>) requested)));
            return;
        }
        consumer.accept(new Helper<>((Registry<T>) registry));
    }

    public <T> void register(Registry<T> target, Consumer<RegisterHelper<T>> consumer) {
        if (target != registry) {
            throw new IllegalStateException("Cannot register into a different registry from this event");
        }
        consumer.accept(new Helper<>(target));
    }

    /** Registers into this event's registry; NeoForge exposes this as an interface. */
    public interface RegisterHelper<T> {

        default void register(ResourceKey<T> key, T value) {
            register(key.location(), value);
        }

        void register(ResourceLocation id, T value);
    }

    private record Helper<T>(Registry<T> registry) implements RegisterHelper<T> {

        @Override
        public void register(ResourceLocation id, T value) {
            if (Boolean.getBoolean("puzzle.debug.registry")) {
                System.out.println("[Puzzle] reg " + registry.key().location() + " <- " + id);
            }
            Registry.register(registry, id, value);
        }
    }
}
