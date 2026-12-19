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
package net.neoforged.neoforge.common.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.datafixers.util.Either;

import java.util.Optional;
import java.util.stream.Stream;

/** Extra codec helpers added by NeoForge. */
public final class NeoForgeExtraCodecs {

    private NeoForgeExtraCodecs() {
    }

    public static <T> MapCodec<T> optionalFieldAlwaysWrite(Codec<T> codec, String name, T defaultValue) {
        return codec.optionalFieldOf(name).xmap(optional -> optional.orElse(defaultValue), Optional::of);
    }

    public static <T> MapCodec<T> aliasedFieldOf(Codec<T> codec, String... names) {
        if (names.length == 0) {
            throw new IllegalArgumentException("Must have at least one name!");
        }
        MapCodec<T> mapCodec = codec.fieldOf(names[0]);
        for (int i = 1; i < names.length; i++) {
            mapCodec = mapWithAlternative(mapCodec, codec.fieldOf(names[i]));
        }
        return mapCodec;
    }

    public static <T> MapCodec<T> mapWithAlternative(MapCodec<T> first, MapCodec<? extends T> second) {
        return Codec.mapEither(first, second)
                .xmap(either -> either.map(a -> a, b -> b), Either::left);
    }

    public static <A, E, B> MapCodec<Either<E, B>> dispatchMapOrElse(
            Codec<A> typeCodec,
            java.util.function.Function<? super E, ? extends A> toType,
            java.util.function.Function<? super A, ? extends MapCodec<? extends E>> byType,
            MapCodec<B> fallback) {
        MapCodec<E> dispatch = typeCodec.dispatchMap(toType, byType);
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(com.mojang.serialization.DynamicOps<T> ops) {
                return Stream.concat(dispatch.keys(ops), fallback.keys(ops)).distinct();
            }

            @Override
            public <T> com.mojang.serialization.DataResult<Either<E, B>> decode(
                    com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.MapLike<T> input) {
                if (input.get("type") != null) {
                    return dispatch.decode(ops, input).map(Either::left);
                }
                return fallback.decode(ops, input).map(Either::right);
            }

            @Override
            public <T> com.mojang.serialization.RecordBuilder<T> encode(Either<E, B> input,
                    com.mojang.serialization.DynamicOps<T> ops, com.mojang.serialization.RecordBuilder<T> prefix) {
                return input.map(e -> dispatch.encode(e, ops, prefix), b -> fallback.encode(b, ops, prefix));
            }
        };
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
        return Codec.xor(codec, alternative)
                .xmap(either -> either.map(a -> a, b -> b), Either::left);
    }

    /** NeoForge: decode with the first map codec when it succeeds, otherwise the second. */
    public static <T> MapCodec<T> withAlternative(MapCodec<T> first, MapCodec<? extends T> second) {
        return mapWithAlternative(first, second);
    }
}
