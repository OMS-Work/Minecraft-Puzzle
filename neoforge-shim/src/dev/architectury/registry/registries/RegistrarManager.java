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
package dev.architectury.registry.registries;

import dev.architectury.registry.registries.options.RegistrarOption;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Architectury registrar manager: per-mod-id holder of cached {@link Registrar} instances.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.registry.registries.RegistrarManager}.
 * Registrars are cached per registry key and resolve against the shared family registry service /
 * vanilla registry. Custom-registry builders currently resolve the same vanilla-backed view;
 * registry creation itself is a listed residual.</p>
 */
public final class RegistrarManager {

    private static final Map<String, RegistrarManager> MANAGERS = new ConcurrentHashMap<>();

    private final String modId;
    private final Map<ResourceKey<?>, Registrar<?>> registrars = new ConcurrentHashMap<>();

    private RegistrarManager(String modId) {
        this.modId = modId;
    }

    /** Get the manager for the given mod id, creating it on first use. */
    public static RegistrarManager get(String modId) {
        return MANAGERS.computeIfAbsent(modId, RegistrarManager::new);
    }

    /** Get the registrar for the given registry key, cached per key. */
    @SuppressWarnings("unchecked")
    public <T> Registrar<T> get(ResourceKey<Registry<T>> key) {
        return (Registrar<T>) registrars.computeIfAbsent(key,
                k -> new VanillaBackedRegistrar<>(this, (ResourceKey<Registry<T>>) k));
    }

    /** Get a registrar backed by the supplied vanilla registry. */
    @SuppressWarnings("unchecked")
    public <T> Registrar<T> get(Registry<T> registry) {
        return (Registrar<T>) registrars.computeIfAbsent(registry.key(),
                k -> new VanillaBackedRegistrar<>(this, (ResourceKey<Registry<T>>) k));
    }

    /** Apply the registrar for the given registry key to a consumer. */
    public <T> void forRegistry(ResourceKey<Registry<T>> key, Consumer<Registrar<T>> consumer) {
        consumer.accept(get(key));
    }

    /** Start a registrar builder for a custom registry id. */
    @SafeVarargs
    public final <T> RegistrarBuilder<T> builder(ResourceLocation id, T... examples) {
        return new BuilderImpl<>(this, id);
    }

    /** Owning mod id. */
    public String getModId() {
        return modId;
    }

    /** Builder implementation: options are collected but not bridged in this slice. */
    private static final class BuilderImpl<T> implements RegistrarBuilder<T> {

        private final RegistrarManager manager;
        private final ResourceLocation id;

        private BuilderImpl(RegistrarManager manager, ResourceLocation id) {
            this.manager = manager;
            this.id = id;
        }

        @Override
        public Registrar<T> build() {
            ResourceKey<Registry<T>> key = ResourceKey.createRegistryKey(id);
            return manager.get(key);
        }

        @Override
        public RegistrarBuilder<T> option(RegistrarOption option) {
            // Option kinds are not bridged in this slice; the option is retained for API parity.
            return this;
        }
    }

    /** Supplier accessor used by {@link DeferredRegister} when the manager id is known late. */
    static Supplier<RegistrarManager> supplier(String modId) {
        return () -> get(modId);
    }
}
