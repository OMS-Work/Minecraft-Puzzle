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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Forge's {@code DeferredRegister}.
 *
 * <p>When {@link #register(IEventBus)} is called, this register subscribes to the mod bus and
 * registers its queued entries inside the matching {@link RegisterEvent}, the same way real Forge
 * 1.21.1 does.</p>
 *
 * <p>Family delegation (default-on; {@code -Dpuzzle.platform.family.registry=false} falls back to
 * the legacy NeoForge Pending queue + direct registration path): entries are staged into the
 * {@code platform-forge-family} {@code RegistryService} (STAGED), the {@code ForgeRegisterEventDriver}
 * batch-lands each registry after its event has been posted to every mod bus, and the service freezes
 * once the whole pass ends. Writes after the window closes / after freeze throw
 * {@link IllegalStateException}. A bound NeoForge {@code DeferredHolder} is kept for holder parity,
 * but entries are deliberately NOT mirrored into the NeoForge Pending queue: the central
 * {@code flushAll()} fallback intentionally does not cover family-staged entries, so the deferred
 * supplier is evaluated exactly once at family landing.</p>
 */
public class DeferredRegister<T> {

    private final net.neoforged.neoforge.registries.DeferredRegister<T> delegate;
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modid;
    private final List<RegistryObject<T>> objects = new ArrayList<>();
    private final List<Pending<T>> pending = new ArrayList<>();
    private final Set<IEventBus> subscribedBuses = new HashSet<>();

    private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid) {
        this.registryKey = registryKey;
        this.modid = modid;
        this.delegate = net.neoforged.neoforge.registries.DeferredRegister.create(registryKey, modid);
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

    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modid, name);
        if (ForgeRegistryBridge.enabled()) {
            @SuppressWarnings("unchecked")
            ResourceKey<I> key = (ResourceKey<I>) (ResourceKey<?>) ResourceKey.create(registryKey, id);
            String registryKeyString = ForgeRegistryBridge.registryKey(registryKey);
            String entryId = id.toString();
            // STAGED: only queues a factory; the supplier runs once when the registry is landed.
            ForgeRegistryBridge.service().stage(registryKeyString, entryId, () -> (Object) supplier.get());
            // Bound holder for holder/API parity; NOT added to the NeoForge Pending queue.
            @SuppressWarnings("rawtypes")
            net.neoforged.neoforge.registries.DeferredHolder holder =
                    net.neoforged.neoforge.registries.DeferredHolder.create(key, id);
            RegistryObject<I> object = new RegistryObject<I>(id, key,
                    ForgeRegistryBridge.service(), registryKeyString, entryId, holder);
            @SuppressWarnings("unchecked")
            RegistryObject<T> widened = (RegistryObject<T>) object;
            objects.add(widened);
            return object;
        }
        // The NeoForge queue stores a DeferredHolder; RegistryObject delegates to it.
        net.neoforged.neoforge.registries.DeferredHolder<T, I> holder = registerHolder(name, supplier);
        @SuppressWarnings("unchecked")
        ResourceKey<I> key = (ResourceKey<I>) (ResourceKey<?>) ResourceKey.create(registryKey, id);
        RegistryObject<I> object = new RegistryObject<I>(id, key, holder);
        @SuppressWarnings("unchecked")
        RegistryObject<T> widened = (RegistryObject<T>) object;
        objects.add(widened);
        pending.add(new Pending<>(id, supplier));
        return object;
    }

    @SuppressWarnings("unchecked")
    private <I extends T> net.neoforged.neoforge.registries.DeferredHolder<T, I> registerHolder(
            String name, Supplier<? extends I> supplier) {
        return (net.neoforged.neoforge.registries.DeferredHolder<T, I>) (Object)
                delegate.register(name, supplier);
    }

    /**
     * Subscribes this register to {@code bus} so queued entries are registered inside the matching
     * {@link RegisterEvent}. Repeated calls with the same bus are ignored. The central
     * {@code flushAll()} flush still covers entries added outside this event window.
     */
    public void register(IEventBus bus) {
        if (bus == null || !subscribedBuses.add(bus)) {
            return;
        }
        bus.addListener(EventPriority.NORMAL, false, RegisterEvent.class, this::onRegisterEvent);
    }

    @SuppressWarnings("unchecked")
    private void onRegisterEvent(RegisterEvent event) {
        if (ForgeRegistryBridge.enabled()) {
            // Entries were already staged in RegistryService at register(name, supplier); the
            // driver batch-lands the whole registry right after this event's buses were posted.
            return;
        }
        if (registryKey == null || event.getRegistryKey() == null
                || !registryKey.location().equals(event.getRegistryKey().location())) {
            return;
        }
        for (Pending<T> entry : pending) {
            event.register(registryKey, entry.id(), (Supplier<T>) entry.supplier());
        }
    }

    public Collection<RegistryObject<T>> getEntries() {
        return java.util.Collections.unmodifiableList(objects);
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

    private record Pending<T>(ResourceLocation id, Supplier<? extends T> supplier) {
    }
}
