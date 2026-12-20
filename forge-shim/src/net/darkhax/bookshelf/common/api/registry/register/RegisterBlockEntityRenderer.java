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
package net.darkhax.bookshelf.common.api.registry.register;

import java.util.function.BiConsumer;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Puzzle fallback for the Bookshelf block-entity renderer registrar record.
 */
public record RegisterBlockEntityRenderer(
        BiConsumer<BlockEntityType<?>, BlockEntityRendererProvider<?>> bindFunc) {

    public <T extends BlockEntity> void bind(
            BlockEntityType<T> type, BlockEntityRendererProvider<T> provider) {
    }
}
