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
package net.neoforged.neoforge.common.world;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Map;
import java.util.WeakHashMap;

/** Per-chunk auxiliary light manager backing {@code LevelChunk.getAuxLightManager}. */
public final class LevelChunkAuxiliaryLightManager implements AuxiliaryLightManager {
    public static final String LIGHT_NBT_KEY = "PuzzleAuxLights";

    private static final Map<LevelChunk, LevelChunkAuxiliaryLightManager> MANAGERS = new WeakHashMap<>();

    private final LevelChunk chunk;
    private final Long2ByteMap lights = new Long2ByteOpenHashMap();

    public LevelChunkAuxiliaryLightManager(LevelChunk chunk) {
        this.chunk = chunk;
        this.lights.defaultReturnValue((byte) 0);
    }

    public static LevelChunkAuxiliaryLightManager get(LevelChunk chunk) {
        synchronized (MANAGERS) {
            return MANAGERS.computeIfAbsent(chunk, LevelChunkAuxiliaryLightManager::new);
        }
    }

    public void setLightAt(BlockPos pos, int light) {
        if (light <= 0) {
            lights.remove(pos.asLong());
        } else {
            lights.put(pos.asLong(), (byte) Math.min(15, light));
        }
    }

    public void removeLightAt(BlockPos pos) {
        lights.remove(pos.asLong());
    }

    public int getLightAt(BlockPos pos) {
        return Byte.toUnsignedInt(lights.get(pos.asLong()));
    }

    public ListTag serializeNBT(HolderLookup.Provider registries) {
        return new ListTag();
    }

    public void deserializeNBT(HolderLookup.Provider registries, ListTag nbt) {
    }

    public void deserializeNBT(HolderLookup.Provider registries, Tag nbt) {
    }

    public Packet<?> sendLightDataTo(ClientboundLevelChunkWithLightPacket packet) {
        return packet;
    }

    public void handleLightDataSync(Map<BlockPos, Byte> data) {
        if (data == null) {
            return;
        }
        for (Map.Entry<BlockPos, Byte> entry : data.entrySet()) {
            lights.put(entry.getKey().asLong(), entry.getValue().byteValue());
        }
    }
}
