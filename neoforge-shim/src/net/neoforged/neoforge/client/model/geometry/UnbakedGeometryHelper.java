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
package net.neoforged.neoforge.client.model.geometry;

import com.mojang.math.Transformation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Helpers used by NeoForge geometry loaders to bake elements and transforms. */
public final class UnbakedGeometryHelper {

    private static final Method BAKE_FACE = findBakeFace();
    private static final ResourceLocation MISSING_TEXTURE = ResourceLocation.withDefaultNamespace("block/missingno");

    private UnbakedGeometryHelper() {
    }

    private static Method findBakeFace() {
        try {
            Method method = BlockModel.class.getDeclaredMethod("bakeFace", BlockElement.class,
                    BlockElementFace.class, TextureAtlasSprite.class, Direction.class, ModelState.class);
            method.setAccessible(true);
            return method;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static BakedQuad bakeElementFace(BlockElement element, BlockElementFace face,
            TextureAtlasSprite sprite, Direction direction, ModelState modelState) {
        if (element == null || face == null || sprite == null || direction == null || modelState == null
                || BAKE_FACE == null) {
            return null;
        }
        try {
            return (BakedQuad) BAKE_FACE.invoke(null, element, face, sprite, direction, modelState);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static List<BakedQuad> bakeElements(List<BlockElement> elements,
            Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState) {
        List<BakedQuad> quads = new ArrayList<>();
        if (elements == null || spriteGetter == null || modelState == null) {
            return quads;
        }
        for (BlockElement element : elements) {
            if (element == null || element.faces == null) {
                continue;
            }
            for (Map.Entry<Direction, BlockElementFace> entry : element.faces.entrySet()) {
                BlockElementFace face = entry.getValue();
                if (face == null) {
                    continue;
                }
                TextureAtlasSprite sprite;
                try {
                    sprite = spriteGetter.apply(material(face.texture()));
                } catch (Throwable failure) {
                    continue;
                }
                if (sprite == null) {
                    continue;
                }
                BakedQuad quad = bakeElementFace(element, face, sprite, entry.getKey(), modelState);
                if (quad != null) {
                    quads.add(quad);
                }
            }
        }
        return quads;
    }

    private static Material material(String texture) {
        String path = texture == null ? "" : texture;
        if (path.startsWith("#")) {
            path = path.substring(1);
        }
        ResourceLocation location = ResourceLocation.tryParse(path);
        if (location == null) {
            location = MISSING_TEXTURE;
        }
        return new Material(TextureAtlas.LOCATION_BLOCKS, location);
    }

    public static ModelState composeRootTransformIntoModelState(ModelState modelState,
            Transformation rootTransform) {
        if (modelState == null || rootTransform == null) {
            return modelState;
        }
        return new ModelState() {
            @Override
            public Transformation getRotation() {
                return rootTransform.compose(modelState.getRotation());
            }

            @Override
            public boolean isUvLocked() {
                return modelState.isUvLocked();
            }
        };
    }
}
