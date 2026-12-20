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
package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Forge's {@code DeferredRegister}.
 *
 * <p>Family delegation is the only registration path after the P5 cleanup (round8): entries are
 * staged into the {@code platform-forge-family} {@code RegistryService} (STAGED), the
 * {@code ForgeRegisterEventDriver} batch-lands each registry after its {@code RegisterEvent} has
 * been posted to every mod bus, and the service freezes once the whole pass ends. Writes after the
 * window closes / after freeze throw {@link IllegalStateException}. A bound NeoForge
 * {@code DeferredHolder} is kept for holder parity, but entries are deliberately NOT mirrored into
 * the NeoForge Pending queue: the central {@code flushAll()} fallback intentionally does not cover
 * family-staged entries, so the deferred supplier is evaluated exactly once at family landing.</p>
 */
public class DeferredRegister<T> {

    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modid;
    private final List<RegistryObject<T>> objects = new ArrayList<>();

    private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        this.registryKey = registryKey;
        this.modid = modid;
    }

    public static <B> DeferredRegister<B> create(ResourceKey<? extends Registry<B>> registryKey, String modid) {
        return new DeferredRegister<>(registryKey, modid);
    }

    public static <B> DeferredRegister<B> create(ResourceLocation registryName, String modid) {
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<B>> key = (ResourceKey<? extends Registry<B>>) (ResourceKey<?>)
                ResourceKey.createRegistryKey(registryName);
        return new DeferredRegister<>(key, modid);
    }

    public static <B> DeferredRegister<B> create(IForgeRegistry<B> registry, String modid) {
        return new DeferredRegister<>(registry.getRegistryKey(), modid);
    }

    @SuppressWarnings("unchecked")
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modid, name);
        ResourceKey<I> key = (ResourceKey<I>) (ResourceKey<?>) ResourceKey.create(registryKey, id);
        String registryKeyString = ForgeRegistryBridge.registryKey(registryKey);
        String entryId = id.toString();
        // STAGED: only queues a factory; the supplier runs once when the registry is landed.
        ForgeRegistryBridge.service().stage(registryKeyString, entryId, () -> (Object) supplier.get());
        // Bound holder for holder/API parity; NOT added to the NeoForge Pending queue.
        @SuppressWarnings("rawtypes")
        net.neoforged.neoforge.registries.DeferredHolder holder =
                net.neoforged.neoforge.registries.DeferredHolder.create(key, id);
        RegistryObject<I> object = new RegistryObject<>(id, key,
                ForgeRegistryBridge.service(), registryKeyString, entryId, holder);
        objects.add((RegistryObject<T>) (Object) object);
        return object;
    }

    /**
     * Source-compatibility hook: Forge mods call this from their constructor. Entries were already
     * staged at {@link #register(String, Supplier)} time; the driver batch-lands the registry after
     * the RegisterEvent pass, so no per-bus listener is needed here anymore.
     */
    public void register(IEventBus bus) {
        // Intentionally empty after the legacy per-bus registration path was removed.
    }

    public Collection<RegistryObject<T>> getEntries() {
        return Collections.unmodifiableList(objects);
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return registryKey;
    }

    public ResourceLocation getRegistryName() {
        return registryKey.location();
    }

    public TagKey<T> createTagKey(String name) {
        return TagKey.create(registryKey, ResourceLocation.fromNamespaceAndPath(modid, name));
    }

    public TagKey<T> createTagKey(ResourceLocation id) {
        return TagKey.create(registryKey, id);
    }

    /**
     * Holder for a Forge-added registry (e.g. {@code ForgeRegistries.INGREDIENT_SERIALIZERS}).
     * Puzzle fallback backs it with an in-memory registry; the dedicated-server bootstrap
     * path only needs field resolution and read-back, not the full Forge registry lifecycle.
     */
    public static final class RegistryHolder<V> implements Supplier<IForgeRegistry<V>> {

        private final ResourceKey<? extends Registry<V>> registryKey;
        private final MemoryRegistry<V> registry;

        public RegistryHolder(ResourceKey<? extends Registry<V>> registryKey) {
            this.registryKey = registryKey;
            this.registry = new MemoryRegistry<>(registryKey);
        }

        public ResourceKey<? extends Registry<V>> getKey() {
            return this.registryKey;
        }

        @Override
        public IForgeRegistry<V> get() {
            return this.registry;
        }

        /** In-memory {@link IForgeRegistry} fallback for the holder. */
        private static final class MemoryRegistry<V> implements IForgeRegistry<V> {

            private final ResourceKey<Registry<V>> key;
            private final Map<ResourceLocation, V> entries = new LinkedHashMap<>();

            @SuppressWarnings("unchecked")
            MemoryRegistry(ResourceKey<? extends Registry<V>> key) {
                this.key = (ResourceKey<Registry<V>>) key;
            }

            @Override
            public ResourceKey<Registry<V>> getRegistryKey() {
                return this.key;
            }

            @Override
            public ResourceLocation getRegistryName() {
                return this.key.location();
            }

            @Override
            public void register(String k, V value) {
                register(ResourceLocation.parse(k), value);
            }

            @Override
            public void register(ResourceLocation id, V value) {
                this.entries.putIfAbsent(id, value);
            }

            @Override
            public boolean containsKey(ResourceLocation id) {
                return this.entries.containsKey(id);
            }

            @Override
            public boolean containsValue(V value) {
                return this.entries.containsValue(value);
            }

            @Override
            public V getValue(ResourceLocation id) {
                return this.entries.get(id);
            }

            @Override
            public ResourceLocation getKey(V value) {
                for (Map.Entry<ResourceLocation, V> entry : this.entries.entrySet()) {
                    if (entry.getValue() == value) {
                        return entry.getKey();
                    }
                }
                return null;
            }

            @Override
            public Set<ResourceLocation> getKeys() {
                return new LinkedHashSet<>(this.entries.keySet());
            }

            @Override
            public Collection<V> getValues() {
                return new ArrayList<>(this.entries.values());
            }

            @Override
            public Set<Map.Entry<ResourceKey<V>, V>> getEntries() {
                Set<Map.Entry<ResourceKey<V>, V>> out = new LinkedHashSet<>();
                for (Map.Entry<ResourceLocation, V> e : this.entries.entrySet()) {
                    ResourceKey<V> k = ResourceKey.create((ResourceKey<Registry<V>>) this.key, e.getKey());
                    out.add(Map.entry(k, e.getValue()));
                }
                return out;
            }
        }
    }
}