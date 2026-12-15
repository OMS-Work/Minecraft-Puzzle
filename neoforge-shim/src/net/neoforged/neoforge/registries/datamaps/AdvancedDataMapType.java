/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
