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
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Forge's registry event: fired once per registry on every Forge mod's event bus. */
public class RegisterEvent extends Event implements IModBusEvent {

    private final ResourceKey<? extends Registry<?>> registryKey;
    private final Registry<?> vanillaRegistry;

    public RegisterEvent(ResourceKey<? extends Registry<?>> registryKey, Registry<?> vanillaRegistry) {
        this.registryKey = registryKey;
        this.vanillaRegistry = vanillaRegistry;
    }

    public ResourceKey<? extends Registry<?>> getRegistryKey() {
        return registryKey;
    }

    @SuppressWarnings("unchecked")
    public <T> Registry<T> getVanillaRegistry() {
        return (Registry<T>) vanillaRegistry;
    }

    /**
     * Shim parity with real Forge: there is no per-event {@code ForgeRegistry} wrapper in this
     * loader; forge registries are exposed through {@link ForgeRegistries}. Returns {@code null},
     * exactly as real Forge does for vanilla-only registries.
     *
     * <p>Blocker to a non-null stub: the real {@code ForgeRegistry} owns entry lifecycle, add/bake/
     * clear/validate/create callbacks, registry snapshots, delegated holders and the tag manager;
     * none of that is modelled here. The existing {@link ForgeRegistries} views are vanilla-backed
     * read/write wrappers whose writes go straight through {@code Registry.register}; they expose
     * none of the Forge-side registry bookkeeping, so handing one back here would silently advertise
     * a Forge registry surface whose Forge-specific semantics are absent, and any mod registering
     * through it would bypass the bookkeeping the real {@code ForgeRegistry} owns. The shim exposes
     * vanilla-backed views from {@link ForgeRegistries}, and {@link #register(ResourceKey,
     * ResourceLocation, Supplier)} writes into the vanilla registry directly. The null placeholder
     * is kept until a real mod exercises {@code getForgeRegistry()} (the batch-5 matrix's seven
     * Forge jars reference this method zero times).</p>
     */
    @SuppressWarnings("unchecked")
    public <T> IForgeRegistry<T> getForgeRegistry() {
        return null;
    }

    public <T> void register(ResourceKey<? extends Registry<T>> key, ResourceLocation id,
                             Supplier<T> supplier) {
        register(key, helper -> helper.register(id, supplier.get()));
    }

    @SuppressWarnings("unchecked")
    public <T> void register(ResourceKey<? extends Registry<T>> key, Consumer<RegisterHelper<T>> consumer) {
        Registry<?> target = vanillaRegistry;
        if (key == null || registryKey == null || !key.location().equals(registryKey.location())) {
            target = key == null ? null
                    : (Registry<?>) net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(key.location());
            if (target == null) {
                return;
            }
        }
        consumer.accept(new Helper<>((Registry<T>) target));
    }

    public interface RegisterHelper<T> {

        default void register(String name, T value) {
            register(ResourceLocation.parse(name), value);
        }

        default void register(ResourceKey<T> key, T value) {
            register(key.location(), value);
        }

        void register(ResourceLocation id, T value);
    }

    private record Helper<T>(Registry<T> registry) implements RegisterHelper<T> {

        @Override
        public void register(ResourceLocation id, T value) {
            if (ForgeRegistryBridge.enabled()) {
                // P4 阶段 D opt-in: stage into the family RegistryService; the driver batch-lands
                // this registry after its RegisterEvent has been posted to every mod bus, and
                // freeze closes the window at the end of the pass.
                ForgeRegistryBridge.service().register(
                        registry.key().location().toString(), id.toString(), value);
                return;
            }
            if (Boolean.getBoolean("puzzle.debug.registry")) {
                System.out.println("[Puzzle] forge reg " + registry.key().location() + " <- " + id);
            }
            Registry.register(registry, id, value);
        }
    }
}
