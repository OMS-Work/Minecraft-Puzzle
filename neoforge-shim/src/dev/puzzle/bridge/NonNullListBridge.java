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
