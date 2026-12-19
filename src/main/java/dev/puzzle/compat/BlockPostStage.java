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
package dev.puzzle.compat;

import dev.puzzle.kernel.ClassTransformer;

/** Re-applies vanilla Block/BlockItem patches after the mixin engine has rebuilt those classes from their raw nodes (FramedBlocks and other mods target BlockItem/Block with mixins). */
public final class BlockPostStage implements ClassTransformer {

    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String BLOCK_ITEM = "net/minecraft/world/item/BlockItem";

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "compat:block-post";
    }

    @Override
    public boolean appliesTo(String name) {
        String normalized = name.replace('.', '/');
        return BLOCK.equals(normalized) || BLOCK_ITEM.equals(normalized);
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        String normalized = name.replace('.', '/');
        try {
            if (BLOCK.equals(normalized)) {
                return BlockAsItemCompat.patch(name, bytes);
            }
            if (BLOCK_ITEM.equals(normalized)) {
                byte[] patched = BlockItemByBlockCompat.patch(name, bytes);
                return BlockItemBlockCompat.patch(name, patched);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] Block post stage failed: " + failure);
        }
        return bytes;
    }
}
