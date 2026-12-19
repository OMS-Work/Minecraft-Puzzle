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
 * 1.21.1 does. Entries are still mirrored into the shared NeoForge deferred queue, so the central
 * {@code flushAll()} startup-window path remains as a fallback: anything the RegisterEvent path
 * missed is flushed there, and a repeated registry key keeps the first value.</p>
 *
 * <p>P4 阶段 D（opt-in，{@code -Dpuzzle.platform.family.registry=true}）：条目改为暂存进
 * {@code platform-forge-family} 的 {@code RegistryService}（STAGED），
 * {@code ForgeRegisterEventDriver} 在每个注册表事件派发后批量落地，并在全部事件结束后
 * freeze；窗口关闭/冻结后写入直接抛 {@link IllegalStateException}。默认关闭时行为与旧路径一致。</p>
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
            RegistryObject<I> object = new RegistryObject<I>(id, key,
                    ForgeRegistryBridge.service(), registryKeyString, entryId);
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
