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

import dev.puzzle.platform.forge.family.registry.RegistryService;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
     * Shim parity with real Forge: a minimal {@link IForgeRegistry} view over this event's registry.
     *
     * <p>Reads go through the vanilla registry, unioning entries staged (and landed) in the family
     * {@link RegistryService}. Writes stage into the family service when delegation is active (the
     * driver batch-lands this registry after its buses, and the window closes at freeze; post-freeze
     * staging throws {@link IllegalStateException}); with the legacy fallback they write the vanilla
     * registry directly, as {@link #register(ResourceKey, ResourceLocation, Supplier)} already does.</p>
     *
     * <p>Honest limits: this view covers the read/write/iteration subset of {@code IForgeRegistry}.
     * The real Forge {@code ForgeRegistry} still owns entry lifecycle, add/bake/clear/validate/create
     * callbacks, registry snapshots, delegated holders and the tag manager; none of that is modelled
     * here. Mods depending on those Forge-specific bookkeeping surfaces are not covered by this view.</p>
     */
    @SuppressWarnings("unchecked")
    public <T> IForgeRegistry<T> getForgeRegistry() {
        RegistryService<Object> service = ForgeRegistryBridge.enabled()
                ? ForgeRegistryBridge.service() : null;
        return (IForgeRegistry<T>) new BridgeRegistry<>(registryKey, vanillaRegistry, service);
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
                // Family delegation (default-on): stage into the RegistryService; the driver
                // batch-lands this registry after its RegisterEvent has been posted to every mod
                // bus, and freeze closes the window at the end of the pass.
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

    /**
     * Minimal {@link IForgeRegistry} view returned by {@link #getForgeRegistry()}. Reads are backed
     * by the vanilla registry (unioning family-staged/landed entries); writes go through the family
     * service when delegation is active, otherwise straight to the vanilla registry.
     */
    private static final class BridgeRegistry<V> implements IForgeRegistry<V> {

        private final ResourceKey<Registry<V>> key;
        private final Registry<V> vanilla;
        private final RegistryService<Object> service;

        @SuppressWarnings("unchecked")
        BridgeRegistry(ResourceKey<?> key, Registry<?> vanilla, RegistryService<Object> service) {
            this.key = (ResourceKey<Registry<V>>) (ResourceKey<?>) key;
            this.vanilla = (Registry<V>) vanilla;
            this.service = service;
        }

        @Override
        public ResourceKey<Registry<V>> getRegistryKey() {
            return key;
        }

        @Override
        public ResourceLocation getRegistryName() {
            return key.location();
        }

        @Override
        public void register(String k, V value) {
            register(ResourceLocation.parse(k), value);
        }

        @Override
        public void register(ResourceLocation id, V value) {
            if (service != null) {
                // STAGED: the driver batch-lands this registry after the RegisterEvent buses;
                // post-freeze staging throws IllegalStateException via the service.
                service.register(key.location().toString(), id.toString(), value);
                return;
            }
            Registry.register(vanilla, id, value);
        }

        @Override
        public boolean containsKey(ResourceLocation id) {
            if (vanilla.containsKey(id)) {
                return true;
            }
            return service != null
                    && service.isPresent(key.location().toString(), id.toString());
        }

        @Override
        public boolean containsValue(V value) {
            return vanilla.getKey(value) != null;
        }

        @Override
        public V getValue(ResourceLocation id) {
            V fromVanilla = vanilla.get(id);
            if (fromVanilla != null) {
                return fromVanilla;
            }
            if (service != null) {
                Optional<Object> staged = service.value(key.location().toString(), id.toString());
                return staged.map(v -> (V) v).orElse(null);
            }
            return null;
        }

        @Override
        public ResourceLocation getKey(V value) {
            return vanilla.getKey(value);
        }

        @Override
        public Set<ResourceLocation> getKeys() {
            return new LinkedHashSet<>(vanilla.keySet());
        }

        @Override
        public Collection<V> getValues() {
            List<V> values = new ArrayList<>();
            for (V value : vanilla) {
                values.add(value);
            }
            return values;
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<Map.Entry<ResourceKey<V>, V>> getEntries() {
            return (Set<Map.Entry<ResourceKey<V>, V>>) (Set<?>) vanilla.entrySet();
        }
    }
}
