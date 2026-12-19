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

    public static <E> E setOrAdd(NonNullList<E> list, int index, E value) {
        if (index == list.size()) {
            list.add(value);
            return value;
        }
        return list.set(index, value);
    }
}
