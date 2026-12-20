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
