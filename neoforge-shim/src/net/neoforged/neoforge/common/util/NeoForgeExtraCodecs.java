/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

/** Extra codec helpers added by NeoForge. */
public final class NeoForgeExtraCodecs {

    private NeoForgeExtraCodecs() {
    }

    public static <T> MapCodec<T> optionalFieldAlwaysWrite(Codec<T> codec, String name, T defaultValue) {
        return codec.optionalFieldOf(name, defaultValue);
    }


    /** NeoForge's "try the first map codec, otherwise the second" combinator. */
    public static <A, B> com.mojang.serialization.MapCodec<com.mojang.datafixers.util.Either<A, B>> xor(
            com.mojang.serialization.MapCodec<A> first, com.mojang.serialization.MapCodec<B> second) {
        return new com.mojang.serialization.MapCodec<>() {
            @Override
            public <T> com.mojang.serialization.DataResult<com.mojang.datafixers.util.Either<A, B>> decode(
                    com.mojang.serialization.DynamicOps<T> ops,
                    com.mojang.serialization.MapLike<T> input) {
                com.mojang.serialization.DataResult<A> left = first.decode(ops, input);
                if (left.result().isPresent()) {
                    return left.map(com.mojang.datafixers.util.Either::left);
                }
                com.mojang.serialization.DataResult<B> right = second.decode(ops, input);
                if (right.result().isPresent()) {
                    return right.map(com.mojang.datafixers.util.Either::right);
                }
                return com.mojang.serialization.DataResult.error(() -> "xor: neither codec matched");
            }

            @Override
            public <T> com.mojang.serialization.RecordBuilder<T> encode(
                    com.mojang.datafixers.util.Either<A, B> input,
                    com.mojang.serialization.DynamicOps<T> ops,
                    com.mojang.serialization.RecordBuilder<T> prefix) {
                if (input.left().isPresent()) {
                    return first.encode(input.left().get(), ops, prefix);
                }
                return second.encode(input.right().orElseThrow(), ops, prefix);
            }

            @Override
            public <T> java.util.stream.Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                return java.util.stream.Stream.concat(first.keys(ops), second.keys(ops));
            }
        };
    }

    public static <T> Codec<T> withAlternative(Codec<T> codec, Codec<? extends T> alternative) {
        return codec;
    }

    /** NeoForge: decode with the first map codec when it succeeds, otherwise the second. */
    public static <T> MapCodec<T> withAlternative(MapCodec<T> first, MapCodec<? extends T> second) {
        return new MapCodec<T>() {
            @Override
            public <U> com.mojang.serialization.DataResult<T> decode(
                    com.mojang.serialization.DynamicOps<U> ops, com.mojang.serialization.MapLike<U> input) {
                com.mojang.serialization.DataResult<T> left = first.decode(ops, input);
                if (left.result().isPresent()) {
                    return left;
                }
                return second.decode(ops, input).map(value -> value);
            }

            @Override
            public <U> com.mojang.serialization.RecordBuilder<U> encode(T input,
                    com.mojang.serialization.DynamicOps<U> ops, com.mojang.serialization.RecordBuilder<U> prefix) {
                return first.encode(input, ops, prefix);
            }

            @Override
            public <U> java.util.stream.Stream<U> keys(com.mojang.serialization.DynamicOps<U> ops) {
                return java.util.stream.Stream.concat(first.keys(ops), second.keys(ops));
            }
        };
    }
}
