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
package net.neoforged.neoforge.common.extensions;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.codec.StreamEncoder;
import org.apache.commons.lang3.function.TriConsumer;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

/** NeoForge extension implemented by patching FriendlyByteBuf (see NeoForgeVanillaMembersCompat). */
public interface IFriendlyByteBufExtension {

    private FriendlyByteBuf self() {
        return (FriendlyByteBuf) this;
    }

    default <T> void writeObjectCollection(Collection<T> collection, BiConsumer<T, FriendlyByteBuf> writer) {
        self().writeCollection(collection, (buf, value) -> writer.accept(value, buf));
    }

    default <T> T[] readArray(IntFunction<T[]> factory, StreamDecoder<? super FriendlyByteBuf, T> decoder) {
        int size = self().readVarInt();
        T[] array = factory.apply(size);
        for (int i = 0; i < size; i++) {
            array[i] = decoder.decode(self());
        }
        return array;
    }

    default <T> FriendlyByteBuf writeArray(T[] array, StreamEncoder<? super FriendlyByteBuf, T> encoder) {
        self().writeVarInt(array.length);
        for (T value : array) {
            encoder.encode(self(), value);
        }
        return self();
    }

    default FriendlyByteBuf writeByte(byte value) {
        return self().writeByte((int) value);
    }

    default <K, V> Map<K, V> readMap(StreamDecoder<? super FriendlyByteBuf, K> keyDecoder,
                                     BiFunction<FriendlyByteBuf, K, V> valueDecoder) {
        int size = self().readVarInt();
        Map<K, V> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            K key = keyDecoder.decode(self());
            map.put(key, valueDecoder.apply(self(), key));
        }
        return map;
    }

    default <K, V> void writeMap(Map<K, V> map, StreamEncoder<? super FriendlyByteBuf, K> keyEncoder,
                                 TriConsumer<FriendlyByteBuf, K, V> valueEncoder) {
        self().writeVarInt(map.size());
        map.forEach((key, value) -> {
            keyEncoder.encode(self(), key);
            valueEncoder.accept(self(), key, value);
        });
    }
}
