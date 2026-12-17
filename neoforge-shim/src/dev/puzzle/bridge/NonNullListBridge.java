/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.bridge;

import com.mojang.serialization.Codec;
import net.minecraft.core.NonNullList;

import java.util.Collection;
import java.util.function.Function;

/** NeoForge's NonNullList helpers, implemented against the vanilla game classes. */
public final class NonNullListBridge {
    private NonNullListBridge() {
    }

    @SuppressWarnings("unchecked")
    public static <E> NonNullList<E> copyOf(Collection<? extends E> collection) {
        return NonNullList.of(null, (E[]) collection.toArray());
    }

    public static <E> Codec<NonNullList<E>> codecOf(Codec<E> codec) {
        return codec.listOf().xmap(NonNullListBridge::copyOf, Function.identity());
    }

    /**
     * Replaces an existing element, or appends at the logical end when a mod targets the first
     * not-yet-present slot. Used only by narrowly scoped mod compatibility patches.
     */
    public static <E> E setOrAdd(NonNullList<E> list, int index, E value) {
        if (index == list.size()) {
            list.add(value);
            return value;
        }
        return list.set(index, value);
    }
}
