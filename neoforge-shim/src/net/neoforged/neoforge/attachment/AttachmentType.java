/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.attachment;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;

public final class AttachmentType<T> {

    private final Supplier<T> defaultValue;
    private java.util.function.Function<AttachmentType<T>, T> factory;

    private AttachmentType(Supplier<T> defaultValue) {
        this.defaultValue = defaultValue;
    }

    public static <T> Builder<T> serializable(Supplier<T> defaultValue) {
        return new Builder<>(defaultValue);
    }

    public static <T> Builder<T> builder(Supplier<T> supplier) {
        return new Builder<>(supplier);
    }

    public static <T> Builder<T> builder(java.util.function.Function<AttachmentType<T>, T> factory) {
        Builder<T> builder = new Builder<>(() -> null);
        builder.factory = factory;
        return builder;
    }

    public static <T> Builder<T> serializable(
            java.util.function.Function<AttachmentType<T>, IAttachmentSerializer<?, T>> serializer) {
        return new Builder<>(() -> null);
    }

    public T defaultValue() {
        T custom = factory == null ? null : factory.apply(this);
        return custom != null ? custom : defaultValue.get();
    }

    public static final class Builder<T> {
        private final Supplier<T> supplier;
        private java.util.function.Function<AttachmentType<T>, T> factory;

        private Builder(Supplier<T> supplier) {
            this.supplier = supplier;
        }

        public Builder<T> copyOnDeath() {
            return this;
        }

        public Builder<T> serializable(Supplier<Codec<T>> codec) {
            return this;
        }

        public Builder<T> serializable(Codec<T> codec) {
            return this;
        }

        /** NeoForge alias used by 1.21.1 mods. */
        public Builder<T> serialize(Codec<T> codec) {
            return this;
        }

        public Builder<T> serialize(Codec<T> codec, java.util.function.Predicate<T> predicate) {
            return this;
        }

        /** NeoForge 1.21.1: instance serializers (read/write against the attachment holder). */
        public Builder<T> serialize(IAttachmentSerializer<?, T> serializer) {
            return this;
        }

        /** NeoForge 1.21.1: copy handlers for data transfer / death. */
        public Builder<T> copyHandler(IAttachmentCopyHandler<T> handler) {
            return this;
        }

        public Builder<T> sync(net.minecraft.network.codec.StreamCodec<?, T> codec) {
            return this;
        }

        public AttachmentType<T> build() {
            AttachmentType<T> type = new AttachmentType<>(supplier);
            if (factory != null) {
                type.factory = factory;
            }
            return type;
        }
    }
}
