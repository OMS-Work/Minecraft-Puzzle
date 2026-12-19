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

/** Data map type with an optional remover codec and a custom merge function. */
public final class AdvancedDataMapType<T, V> extends DataMapType<T, V> {

    private final Codec<?> remover;
    private final DataMapValueMerger<T, V> merger;

    private AdvancedDataMapType(ResourceLocation id, ResourceKey<? extends Registry<T>> registryKey,
                                Codec<V> codec, Codec<V> networkCodec, boolean mandatorySync,
                                Codec<?> remover, DataMapValueMerger<T, V> merger) {
        super(id, registryKey, codec, networkCodec, mandatorySync);
        this.remover = remover;
        this.merger = merger;
    }

    public Codec<?> remover() {
        return remover;
    }

    public DataMapValueMerger<T, V> merger() {
        return merger;
    }

    public static <T, V> Builder<T, V> builder(ResourceLocation id,
                                               ResourceKey<? extends Registry<T>> registryKey,
                                               Codec<V> codec) {
        return new Builder<>(id, registryKey, codec);
    }

    public static final class Builder<T, V> extends DataMapType.Builder<T, V> {

        private Codec<?> remover;
        private DataMapValueMerger<T, V> merger;

        private Builder(ResourceLocation id, ResourceKey<? extends Registry<T>> registryKey, Codec<V> codec) {
            super(id, registryKey, codec);
        }

        @Override
        public Builder<T, V> synced(Codec<V> codec) {
            super.synced(codec);
            return this;
        }

        @Override
        public Builder<T, V> synced(Codec<V> codec, boolean mandatorySync) {
            super.synced(codec, mandatorySync);
            return this;
        }

        @Override
        public Builder<T, V> mandatorySync(boolean mandatorySync) {
            super.mandatorySync(mandatorySync);
            return this;
        }

        public Builder<T, V> remover(Codec<?> remover) {
            this.remover = remover;
            return this;
        }

        public Builder<T, V> merger(DataMapValueMerger<T, V> merger) {
            this.merger = merger;
            return this;
        }

        @Override
        public AdvancedDataMapType<T, V> build() {
            return new AdvancedDataMapType<>(id, registryKey, codec, networkCodec, mandatorySync, remover, merger);
        }
    }
}
