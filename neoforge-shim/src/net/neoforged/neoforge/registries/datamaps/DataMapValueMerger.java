/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.datamaps;

import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

/** Merges two data map values when both a tag and a direct entry provide one. */
@FunctionalInterface
public interface DataMapValueMerger<R, T> {

    T merge(Registry<R> registry,
            Either<TagKey<R>, ResourceKey<R>> first,
            T firstValue,
            Either<TagKey<R>, ResourceKey<R>> second,
            T secondValue);

    static <T, R> DataMapValueMerger<R, T> defaultMerger() {
        return (registry, first, firstValue, second, secondValue) -> secondValue;
    }

    static <T, R> DataMapValueMerger<R, List<T>> listMerger() {
        return (registry, first, firstValue, second, secondValue) -> {
            List<T> merged = new ArrayList<>(firstValue);
            merged.addAll(secondValue);
            return List.copyOf(merged);
        };
    }

    static <T, R> DataMapValueMerger<R, Set<T>> setMerger() {
        return (registry, first, firstValue, second, secondValue) -> {
            Set<T> merged = new HashSet<>(firstValue);
            merged.addAll(secondValue);
            return Set.copyOf(merged);
        };
    }

    static <K, V, R> DataMapValueMerger<R, Map<K, V>> mapMerger() {
        return (registry, first, firstValue, second, secondValue) -> {
            Map<K, V> merged = new LinkedHashMap<>(firstValue);
            merged.putAll(secondValue);
            return Map.copyOf(merged);
        };
    }
}
