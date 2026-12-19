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

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.List;

/** Builder used by NeoForge mods for dynamic registries. */
public class RegistryBuilder<T> {

    private final ResourceKey<? extends Registry<T>> key;
    private final List<Object> callbacks = new ArrayList<>();
    private net.minecraft.resources.ResourceLocation defaultKey;
    private boolean sync;
    private boolean intrusiveHolders;
    private int maxId = Integer.MAX_VALUE;
    private boolean registrationCheck = true;

    public RegistryBuilder(ResourceKey<? extends Registry<T>> key) {
        this.key = key;
    }

    public RegistryBuilder<T> sync(boolean sync) {
        this.sync = sync;
        return this;
    }

    public RegistryBuilder<T> defaultKey(ResourceKey<T> key) {
        this.defaultKey = key.location();
        return this;
    }

    public RegistryBuilder<T> defaultKey(net.minecraft.resources.ResourceLocation id) {
        this.defaultKey = id;
        return this;
    }

    public RegistryBuilder<T> withIntrusiveHolders() {
        this.intrusiveHolders = true;
        return this;
    }

    public RegistryBuilder<T> withIntrusiveHolders(boolean intrusive) {
        this.intrusiveHolders = intrusive;
        return this;
    }

    public RegistryBuilder<T> callback(net.neoforged.neoforge.registries.callback.RegistryCallback<T> callback) {
        callbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> onAdd(net.neoforged.neoforge.registries.callback.AddCallback<T> callback) {
        callbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> onBake(net.neoforged.neoforge.registries.callback.BakeCallback<T> callback) {
        callbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> onClear(net.neoforged.neoforge.registries.callback.ClearCallback<T> callback) {
        callbacks.add(callback);
        return this;
    }

    public RegistryBuilder<T> maxId(int maxId) {
        this.maxId = maxId;
        return this;
    }

    public RegistryBuilder<T> disableRegistrationCheck() {
        this.registrationCheck = false;
        return this;
    }

    @SuppressWarnings("unchecked")
    public Registry<T> create() {
        return new MappedRegistry<>((ResourceKey<? extends Registry<T>>) key,
                com.mojang.serialization.Lifecycle.stable(), intrusiveHolders);
    }
}
