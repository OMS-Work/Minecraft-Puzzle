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
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Datagen-only blockstate provider; Puzzle never runs datagen, methods only need to link. */
public abstract class BlockStateProvider implements DataProvider {

    protected final ExistingFileHelper existingFileHelper;
    protected final String modid;

    protected BlockStateProvider(Object output, ExistingFileHelper existingFileHelper, String modid) {
        this.existingFileHelper = existingFileHelper;
        this.modid = modid;
    }

    public BlockModelProvider models() {
        return null;
    }

    protected ResourceLocation key(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    public Object getVariantBuilder(Block block) {
        return null;
    }

    public Object getMultipartBuilder(Block block) {
        return null;
    }

    public void simpleBlockItem(Block block, ModelFile model) {
    }

    public void simpleBlock(Block block, ModelFile model) {
    }

    public void simpleBlock(Block block, Object... models) {
    }

    public void horizontalBlock(Block block, ResourceLocation side, ResourceLocation front,
                                ResourceLocation top) {
    }

    public void cubeAll(Block block) {
    }

    public void stairsBlock(Block block, ResourceLocation texture) {
    }

    public void slabBlock(Block block, ResourceLocation doubleslab, ResourceLocation texture) {
    }

    public void fenceBlock(Block block, ResourceLocation texture) {
    }

    public void wallBlock(Block block, ResourceLocation texture) {
    }

    public void buttonBlock(Block block, ResourceLocation texture) {
    }

    public void logBlock(Block block, ResourceLocation side, ResourceLocation top) {
    }

    public void axisBlock(Block block, ResourceLocation side, ResourceLocation end) {
    }

    public void paneBlock(Block block, ResourceLocation pane, ResourceLocation edge) {
    }
}
