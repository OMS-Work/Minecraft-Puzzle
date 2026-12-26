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
package net.neoforged.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import org.joml.Matrix4f;

import java.util.List;
import java.util.function.Function;

/** Client-side helper hooks. */
public final class ClientHooks {

    private ClientHooks() {
    }

    /** Render-stage events are not yet wired into the vanilla renderer; keep the call safe for mods that emit them. */
    public static void dispatchRenderStage(RenderType type, LevelRenderer renderer, Matrix4f modelView,
                                           Matrix4f projection, int renderTick, Camera camera, Frustum frustum) {
    }

    public static List<BlockElement> fixItemModelSeams(List<BlockElement> elements, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
        return elements;
    }

    public static List<AddSectionGeometryEvent.AdditionalSectionRenderer> gatherAdditionalRenderers(BlockPos pos, Level level) {
        AddSectionGeometryEvent event = new AddSectionGeometryEvent(pos, level);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event.getAdditionalRenderers();
    }

    public static void addAdditionalGeometry(List<AddSectionGeometryEvent.AdditionalSectionRenderer> renderers,
                                             Function<RenderType, VertexConsumer> bufferLookup,
                                             RenderChunkRegion region, PoseStack poseStack) {
        if (renderers.isEmpty()) {
            return;
        }
        AddSectionGeometryEvent.SectionRenderingContext context =
                new AddSectionGeometryEvent.SectionRenderingContext(bufferLookup, region, poseStack);
        for (AddSectionGeometryEvent.AdditionalSectionRenderer renderer : renderers) {
            renderer.render(context);
        }
    }
}
