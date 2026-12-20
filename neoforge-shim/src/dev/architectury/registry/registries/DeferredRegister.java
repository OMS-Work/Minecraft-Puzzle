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

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Architectury deferred register: accumulates deferred entry suppliers for one registry.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.registry.registries.DeferredRegister}.
 * Entries are staged through the owning {@link Registrar} at {@link #register(ResourceLocation, Supplier)}
 * time; final landing follows the family registry lifecycle.</p>
 *
 * @param <T> registered value type
 */
public final class DeferredRegister<T> {

    private final Supplier<RegistrarManager> managerSupplier;
    private final ResourceKey<Registry<T>> registryKey;
    private final List<RegistrySupplier<T>> entries = new CopyOnWriteArrayList<>();

    private DeferredRegister(Supplier<RegistrarManager> managerSupplier,
                             ResourceKey<Registry<T>> registryKey) {
        this.managerSupplier = managerSupplier;
        this.registryKey = registryKey;
    }

    /** Create a deferred register for the given mod id and registry key. */
    public static <T> DeferredRegister<T> create(String modId, ResourceKey<Registry<T>> registryKey) {
        return new DeferredRegister<>(() -> RegistrarManager.get(modId), registryKey);
    }

    /** Stage a deferred entry by string id. */
    public <R extends T> RegistrySupplier<R> register(String id, Supplier<? extends R> supplier) {
        return register(ResourceLocation.parse(id), supplier);
    }

    /** Stage a deferred entry by id. */
    @SuppressWarnings("unchecked")
    public <R extends T> RegistrySupplier<R> register(ResourceLocation id, Supplier<? extends R> supplier) {
        Registrar<R> registrar = (Registrar<R>) getRegistrar();
        RegistrySupplier<R> staged = registrar.register(id, (Supplier<R>) supplier);
        entries.add((RegistrySupplier<T>) staged);
        return staged;
    }

    /** Finalization hook: entries are already staged; landing follows the family lifecycle. */
    public void register() {
        // Deliberately empty: see class documentation.
    }

    /** Iterate the staged suppliers in registration order. */
    public Iterator<RegistrySupplier<T>> iterator() {
        return entries.iterator();
    }

    /** Owning registrar manager. */
    public RegistrarManager getRegistrarManager() {
        return managerSupplier.get();
    }

    /** Owning registrar for the registry key. */
    public Registrar<T> getRegistrar() {
        return getRegistrarManager().get(registryKey);
    }
}
