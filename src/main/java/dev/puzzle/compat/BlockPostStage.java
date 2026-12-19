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
