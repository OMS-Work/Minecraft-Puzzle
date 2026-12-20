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

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraftforge.registries.ForgeRegistryBridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Vanilla-backed {@link Registrar}: resolves entries through the shared family {@code RegistryService}
 * (STAGED→land→freeze path) and falls back to the vanilla registry.
 *
 * <p>Registration, lookup, id/raw-id/holder access are real. Deferred-entry listener firing is a
 * listed residual: listeners registered before landing are stored, but the later-resolution
 * callback into the family landing path is not wired in this slice.</p>
 *
 * @param <T> registered value type
 */
final class VanillaBackedRegistrar<T> implements Registrar<T> {

    private final RegistrarManager manager;
    private final ResourceKey<Registry<T>> registryKey;
    private final Map<ResourceLocation, List<Consumer<T>>> listeners = new ConcurrentHashMap<>();
    private Registry<T> cachedRegistry;

    VanillaBackedRegistrar(RegistrarManager manager, ResourceKey<Registry<T>> registryKey) {
        this.manager = manager;
        this.registryKey = registryKey;
    }

    @Override
    public RegistrySupplier<T> delegate(ResourceLocation id) {
        ResourceKey<T> entryKey = ResourceKey.create(registryKey, id);
        return new RegistrySupplier.HolderBacked<>(manager, this, registryKey.location(), id, entryKey);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R extends T> RegistrySupplier<R> wrap(R value) {
        ResourceLocation found = getId(value);
        ResourceLocation id = found != null
                ? found
                : ResourceLocation.fromNamespaceAndPath(manager.getModId(),
                        "wrapped_" + Integer.toHexString(System.identityHashCode(value)));
        ResourceKey<R> entryKey = ResourceKey.create((ResourceKey) registryKey, id);
        return new RegistrySupplier.HolderBacked<>(manager, (Registrar<R>) this,
                registryKey.location(), id, entryKey, value);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R extends T> RegistrySupplier<R> register(ResourceLocation id, Supplier<R> supplier) {
        ForgeRegistryBridge.service().stage(serviceKey(), id.toString(), supplier);
        return (RegistrySupplier<R>) delegate(id);
    }

    @Override
    public ResourceLocation getId(T value) {
        Registry<T> registry = registry();
        return registry == null || value == null ? null : registry.getKey(value);
    }

    @Override
    public int getRawId(T value) {
        Registry<T> registry = registry();
        return registry == null || value == null ? -1 : registry.getId(value);
    }

    @Override
    public Optional<ResourceKey<T>> getKey(T value) {
        ResourceLocation location = getId(value);
        return location == null ? Optional.empty() : Optional.of(ResourceKey.create(registryKey, location));
    }

    @Override
    public T get(ResourceLocation id) {
        Optional<Object> staged = ForgeRegistryBridge.service().value(serviceKey(), id.toString());
        if (staged.isPresent()) {
            @SuppressWarnings("unchecked")
            T value = (T) staged.get();
            return value;
        }
        Registry<T> registry = registry();
        return registry == null ? null : registry.get(id);
    }

    @Override
    public T byRawId(int rawId) {
        Registry<T> registry = registry();
        return registry == null ? null : registry.byId(rawId);
    }

    @Override
    public boolean contains(ResourceLocation id) {
        Registry<T> registry = registry();
        return (registry != null && registry.containsKey(id))
                || ForgeRegistryBridge.service().isPresent(serviceKey(), id.toString())
                || ForgeRegistryBridge.service().isStaged(serviceKey(), id.toString());
    }

    @Override
    public boolean containsValue(T value) {
        return value != null && getId(value) != null;
    }

    @Override
    public Set<ResourceLocation> getIds() {
        Registry<T> registry = registry();
        return registry == null ? Set.of() : registry.keySet();
    }

    @Override
    public Set<Map.Entry<ResourceKey<T>, T>> entrySet() {
        Registry<T> registry = registry();
        return registry == null ? Set.of() : registry.entrySet();
    }

    @Override
    public ResourceKey<? extends Registry<T>> key() {
        return registryKey;
    }

    @Override
    public Holder<T> getHolder(ResourceKey<T> key) {
        Registry<T> registry = registry();
        return registry == null ? null : registry.getHolder(key).orElse(null);
    }

    @Override
    public void listen(ResourceLocation id, Consumer<T> consumer) {
        listeners.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(consumer);
        T value = get(id);
        if (value != null) {
            consumer.accept(value);
        }
    }

    @Override
    public java.util.Iterator<T> iterator() {
        List<T> values = new ArrayList<>();
        for (Map.Entry<ResourceKey<T>, T> entry : entrySet()) {
            values.add(entry.getValue());
        }
        return values.iterator();
    }

    private String serviceKey() {
        return registryKey.location().toString();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Registry<T> registry() {
        if (cachedRegistry != null) {
            return cachedRegistry;
        }
        Registry registry = BuiltInRegistries.REGISTRY.get((ResourceKey) registryKey);
        if (registry == null) {
            registry = NeoForgeRegistries.byId(registryKey.location());
        }
        cachedRegistry = (Registry<T>) registry;
        return cachedRegistry;
    }
}
