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
