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
