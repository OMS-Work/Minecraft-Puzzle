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
package net.neoforged.neoforge.registries.datamaps;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Data map type marker with builder. */
public class DataMapType<T, V> {

    private final ResourceLocation id;
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final Codec<V> codec;
    private final Codec<V> networkCodec;
    private final boolean mandatorySync;

    /** Built-in NeoForge data maps are declared without a builder; keep a no-arg form available. */
    public DataMapType() {
        this(null, null, null, null, false);
    }

    protected DataMapType(ResourceLocation id, ResourceKey<? extends Registry<T>> registryKey,
                          Codec<V> codec, Codec<V> networkCodec, boolean mandatorySync) {
        this.id = id;
        this.registryKey = registryKey;
        this.codec = codec;
        this.networkCodec = networkCodec;
        this.mandatorySync = mandatorySync;
    }

    public ResourceLocation id() {
        return id;
    }

    public ResourceKey<? extends Registry<T>> registryKey() {
        return registryKey;
    }

    public Codec<V> codec() {
        return codec;
    }

    public Codec<V> networkCodec() {
        return networkCodec;
    }

    public boolean mandatorySync() {
        return mandatorySync;
    }

    public static <T, V> Builder<T, V> builder(ResourceLocation id,
                                               ResourceKey<? extends Registry<T>> registryKey,
                                               Codec<V> codec) {
        return new Builder<>(id, registryKey, codec);
    }

    public static class Builder<T, V> {

        protected final ResourceLocation id;
        protected final ResourceKey<? extends Registry<T>> registryKey;
        protected final Codec<V> codec;
        protected Codec<V> networkCodec;
        protected boolean mandatorySync;

        protected Builder(ResourceLocation id, ResourceKey<? extends Registry<T>> registryKey, Codec<V> codec) {
            this.id = id;
            this.registryKey = registryKey;
            this.codec = codec;
        }

        public Builder<T, V> synced(Codec<V> codec) {
            this.networkCodec = codec;
            return this;
        }

        public Builder<T, V> synced(Codec<V> codec, Codec<?> networkCodec) {
            this.networkCodec = codec;
            return this;
        }

        public Builder<T, V> synced(Codec<V> codec, boolean mandatorySync) {
            this.networkCodec = codec;
            this.mandatorySync = mandatorySync;
            return this;
        }

        public Builder<T, V> mandatorySync(boolean mandatorySync) {
            this.mandatorySync = mandatorySync;
            return this;
        }

        public DataMapType<T, V> build() {
            return new DataMapType<>(id, registryKey, codec, networkCodec, mandatorySync);
        }
    }
}
