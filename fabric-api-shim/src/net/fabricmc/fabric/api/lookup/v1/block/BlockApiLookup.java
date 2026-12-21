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
package net.fabricmc.fabric.api.lookup.v1.block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Block capability lookup registry. */
public interface BlockApiLookup<A, C> {

    @FunctionalInterface
    interface BlockApiProvider<A, C> {
        A find(Level world, BlockPos pos, BlockState state, BlockEntity blockEntity, C context);
    }

    @FunctionalInterface
    interface BlockEntityApiProvider<A, C> {
        A find(BlockEntity blockEntity, C context);
    }

    static <A, C> BlockApiLookup<A, C> get(ResourceLocation id, Class<A> apiClass, Class<C> contextClass) {
        return new SimpleBlockApiLookup<>(id, apiClass, contextClass);
    }

    default A find(Level world, BlockPos pos, C context) {
        return find(world, pos, world.getBlockState(pos), world.getBlockEntity(pos), context);
    }

    A find(Level world, BlockPos pos, BlockState state, BlockEntity blockEntity, C context);

    default void registerSelf(BlockEntityType<?>... types) {
    }

    default void registerForBlocks(BlockApiProvider<A, C> provider, Block... blocks) {
    }

    default <T extends BlockEntity> void registerForBlockEntity(
            java.util.function.BiFunction<? super T, C, A> provider, BlockEntityType<T> type) {
        registerForBlockEntities((blockEntity, context) ->
                provider.apply((T) blockEntity, context), type);
    }

    default void registerForBlockEntities(BlockEntityApiProvider<A, C> provider, BlockEntityType<?>... types) {
    }

    default void registerFallback(BlockApiProvider<A, C> fallback) {
    }

    ResourceLocation getId();

    Class<A> apiClass();

    Class<C> contextClass();

    BlockApiProvider<A, C> getProvider(Block block);

    final class SimpleBlockApiLookup<A, C> implements BlockApiLookup<A, C> {
        private final ResourceLocation id;
        private final Class<A> apiClass;
        private final Class<C> contextClass;
        private final Map<Block, BlockApiProvider<A, C>> blocks = new ConcurrentHashMap<>();
        private final Map<BlockEntityType<?>, BlockEntityApiProvider<A, C>> blockEntities = new ConcurrentHashMap<>();
        private volatile BlockApiProvider<A, C> fallback;

        SimpleBlockApiLookup(ResourceLocation id, Class<A> apiClass, Class<C> contextClass) {
            this.id = id;
            this.apiClass = apiClass;
            this.contextClass = contextClass;
        }

        @Override
        public A find(Level world, BlockPos pos, BlockState state, BlockEntity blockEntity, C context) {
            if (blockEntity != null) {
                BlockEntityApiProvider<A, C> provider = blockEntities.get(blockEntity.getType());
                if (provider != null) {
                    A found = provider.find(blockEntity, context);
                    if (found != null) {
                        return found;
                    }
                }
            }
            if (state != null) {
                BlockApiProvider<A, C> provider = blocks.get(state.getBlock());
                if (provider != null) {
                    A found = provider.find(world, pos, state, blockEntity, context);
                    if (found != null) {
                        return found;
                    }
                }
            }
            BlockApiProvider<A, C> fallbackProvider = fallback;
            return fallbackProvider == null ? null : fallbackProvider.find(world, pos, state, blockEntity, context);
        }

        @Override
        public void registerForBlocks(BlockApiProvider<A, C> provider, Block... blocks) {
            for (Block block : blocks) {
                if (block != null && provider != null) {
                    this.blocks.put(block, provider);
                }
            }
        }

        @Override
        public void registerForBlockEntities(BlockEntityApiProvider<A, C> provider, BlockEntityType<?>... types) {
            for (BlockEntityType<?> type : types) {
                if (type != null && provider != null) {
                    this.blockEntities.put(type, provider);
                }
            }
        }

        @Override
        public void registerFallback(BlockApiProvider<A, C> fallback) {
            this.fallback = fallback;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public Class<A> apiClass() {
            return apiClass;
        }

        @Override
        public Class<C> contextClass() {
            return contextClass;
        }

        @Override
        public BlockApiProvider<A, C> getProvider(Block block) {
            return blocks.get(block);
        }
    }
}
