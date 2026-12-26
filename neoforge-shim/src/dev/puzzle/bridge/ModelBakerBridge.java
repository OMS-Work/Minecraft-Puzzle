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
 */
package dev.puzzle.bridge;

import java.util.function.Function;
import java.lang.reflect.Field;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;

/** NeoForge's sprites-aware ModelBakerImpl.bakeUncached overload. */
public final class ModelBakerBridge {
    private static final ItemModelGenerator ITEM_MODEL_GENERATOR = itemModelGenerator();

    private ModelBakerBridge() {
    }

    private static ItemModelGenerator itemModelGenerator() {
        try {
            Field field = ModelBakery.class.getDeclaredField("ITEM_MODEL_GENERATOR");
            field.setAccessible(true);
            return (ItemModelGenerator) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static BakedModel bakeUncached(ModelBaker self, UnbakedModel unbaked, ModelState state,
            Function<Material, TextureAtlasSprite> sprites) {
        if (unbaked instanceof BlockModel blockModel && blockModel.getRootModel() == ModelBakery.GENERATION_MARKER) {
            BlockModel generated = ITEM_MODEL_GENERATOR.generateBlockModel(sprites, blockModel);
            return blockModel.bake(self, generated, sprites, state, false);
        }
        return unbaked.bake(self, sprites, state);
    }
}
