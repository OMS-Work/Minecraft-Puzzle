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
package net.neoforged.neoforge.client;

import net.minecraft.client.renderer.RenderType;

import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Set of chunk render types, mirroring NeoForge's bit-set implementation. */
public final class ChunkRenderTypeSet implements Iterable<RenderType> {

    public static final ChunkRenderTypeSet NONE = new ChunkRenderTypeSet(new BitSet());

    private static List<RenderType> CHUNK_RENDER_TYPES_LIST = RenderType.chunkBufferLayers();
    private static RenderType[] CHUNK_RENDER_TYPES =
            CHUNK_RENDER_TYPES_LIST.toArray(new RenderType[0]);

    private final BitSet bits;

    private ChunkRenderTypeSet(BitSet bits) {
        this.bits = bits;
    }

    public static ChunkRenderTypeSet of(RenderType... types) {
        BitSet bits = new BitSet(CHUNK_RENDER_TYPES.length);
        for (RenderType type : types) {
            int index = indexOf(type);
            if (index >= 0) {
                bits.set(index);
            }
        }
        return new ChunkRenderTypeSet(bits);
    }

    public static ChunkRenderTypeSet of(Collection<? extends RenderType> types) {
        BitSet bits = new BitSet(CHUNK_RENDER_TYPES.length);
        for (RenderType type : types) {
            int index = indexOf(type);
            if (index >= 0) {
                bits.set(index);
            }
        }
        return new ChunkRenderTypeSet(bits);
    }

    public static ChunkRenderTypeSet all() {
        BitSet bits = new BitSet(CHUNK_RENDER_TYPES.length);
        bits.set(0, CHUNK_RENDER_TYPES.length);
        return new ChunkRenderTypeSet(bits);
    }

    private static int indexOf(RenderType type) {
        RenderType[] layerList = CHUNK_RENDER_TYPES;
        for (int i = 0; i < layerList.length; i++) {
            if (layerList[i] == type) {
                return i;
            }
        }
        return -1;
    }

    public boolean contains(RenderType type) {
        int index = indexOf(type);
        return index >= 0 && bits.get(index);
    }

    public boolean isEmpty() {
        return bits.isEmpty();
    }

    public int size() {
        return bits.cardinality();
    }

    public Set<RenderType> asSet() {
        if (bits.isEmpty()) {
            return Collections.emptySet();
        }
        Set<RenderType> result = new LinkedHashSet<>();
        RenderType[] layerList = CHUNK_RENDER_TYPES;
        for (int i = 0; i < layerList.length; i++) {
            if (bits.get(i)) {
                result.add(layerList[i]);
            }
        }
        return Collections.unmodifiableSet(result);
    }

    @Override
    public Iterator<RenderType> iterator() {
        return asSet().iterator();
    }
}
