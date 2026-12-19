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
package net.minecraftforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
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
}