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
package net.neoforged.neoforge.client.model.data;

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IBlockEntityExtension;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Per-level cache of block entity model data used by Sodium and NeoForge baked models. */
public class ModelDataManager {
    public static final Long2ObjectFunction<ModelData> EMPTY_SNAPSHOT = key -> ModelData.EMPTY;

    private static final Map<Level, ModelDataManager> MANAGERS = new WeakHashMap<>();

    private final Thread owningThread = Thread.currentThread();
    private final Level level;
    private final Long2ObjectMap<Set<BlockPos>> needModelDataRefresh = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectMap<Long2ObjectMap<ModelData>> modelDataCache = new Long2ObjectOpenHashMap<>();

    public ModelDataManager(Level level) {
        this.level = level;
    }

    public static ModelDataManager get(Level level) {
        if (level == null) {
            return null;
        }
        synchronized (MANAGERS) {
            return MANAGERS.computeIfAbsent(level, ModelDataManager::new);
        }
    }

    public static void requestRefreshFor(BlockEntity blockEntity) {
        if (blockEntity == null || blockEntity.getLevel() == null || !blockEntity.getLevel().isClientSide) {
            return;
        }
        ModelDataManager manager = get(blockEntity.getLevel());
        if (manager != null) {
            manager.requestRefresh(blockEntity);
        }
    }

    private boolean isOtherThread() {
        return Thread.currentThread() != owningThread;
    }

    public void requestRefresh(BlockEntity blockEntity) {
        if (isOtherThread()) {
            throw new UnsupportedOperationException("Cannot request a refresh from another thread than " + owningThread);
        }
        if (blockEntity == null) {
            throw new NullPointerException("BlockEntity must not be null");
        }
        if (blockEntity.getLevel() != level) {
            throw new IllegalStateException("BlockEntity does not belong to the level owning this manager");
        }
        needModelDataRefresh.computeIfAbsent(SectionPos.asLong(blockEntity.getBlockPos()), k -> new HashSet<>())
                .add(blockEntity.getBlockPos());
    }

    public Long2ObjectMap<ModelData> getAt(SectionPos section) {
        long key = section.asLong();
        refreshAt(key);
        Long2ObjectMap<ModelData> cache = modelDataCache.get(key);
        return cache == null ? Long2ObjectMaps.emptyMap() : Long2ObjectMaps.unmodifiable(cache);
    }

    public ModelData getAt(BlockPos pos) {
        if (!level.isClientSide) {
            throw new IllegalArgumentException("Cannot request model data for server level");
        }
        long sectionKey = SectionPos.asLong(pos);
        refreshAt(sectionKey);
        Long2ObjectMap<ModelData> cache = modelDataCache.getOrDefault(sectionKey, Long2ObjectMaps.emptyMap());
        return cache.getOrDefault(pos.asLong(), ModelData.EMPTY);
    }

    public Long2ObjectFunction<ModelData> snapshotSectionRegion(int minSectionX, int minSectionY, int minSectionZ,
            int maxSectionX, int maxSectionY, int maxSectionZ) {
        if (isOtherThread()) {
            throw new UnsupportedOperationException("Cannot snapshot from another thread than " + owningThread);
        }
        Long2ObjectOpenHashMap<ModelData> snapshot = new Long2ObjectOpenHashMap<>();
        snapshot.defaultReturnValue(ModelData.EMPTY);
        for (int x = minSectionX; x <= maxSectionX; x++) {
            for (int y = minSectionY; y <= maxSectionY; y++) {
                for (int z = minSectionZ; z <= maxSectionZ; z++) {
                    long key = SectionPos.asLong(x, y, z);
                    refreshAt(key);
                    snapshot.putAll(modelDataCache.getOrDefault(key, Long2ObjectMaps.emptyMap()));
                }
            }
        }
        return snapshot.isEmpty() ? EMPTY_SNAPSHOT : snapshot;
    }

    private void refreshAt(long sectionKey) {
        if (isOtherThread()) {
            return;
        }
        Set<BlockPos> positions = needModelDataRefresh.remove(sectionKey);
        if (positions == null) {
            return;
        }
        Long2ObjectMap<ModelData> cache = modelDataCache.computeIfAbsent(sectionKey, k -> new Long2ObjectOpenHashMap<>());
        for (BlockPos pos : positions) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            ModelData data = ModelData.EMPTY;
            if (blockEntity != null && !blockEntity.isRemoved()) {
                data = ((IBlockEntityExtension) blockEntity).getModelData();
                if (data == null) {
                    throw new NullPointerException("Block entity " + blockEntity.getType() + " at " + pos
                            + " returned null model data");
                }
            }
            if (data != ModelData.EMPTY) {
                cache.put(pos.asLong(), data);
            }
        }
    }

    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event == null || !(event.getLevel() instanceof Level clientLevel)) {
            return;
        }
        ModelDataManager manager = get(clientLevel);
        if (manager == null) {
            return;
        }
        int minX = event.getChunk().getPos().getMinBlockX() >> 4;
        int minZ = event.getChunk().getPos().getMinBlockZ() >> 4;
        int minY = clientLevel.getMinSection();
        int maxY = clientLevel.getMaxSection() - 1;
        for (int y = minY; y <= maxY; y++) {
            manager.needModelDataRefresh.remove(SectionPos.asLong(minX, y, minZ));
            manager.modelDataCache.remove(SectionPos.asLong(minX, y, minZ));
        }
    }
}
