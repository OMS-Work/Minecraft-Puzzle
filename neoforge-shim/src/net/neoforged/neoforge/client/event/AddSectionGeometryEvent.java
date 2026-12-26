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
package net.neoforged.neoforge.client.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.model.lighting.QuadLighter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Lets mods add extra geometry to a chunk section during rendering. */
public class AddSectionGeometryEvent extends Event implements IModBusEvent {

    private final Level level;
    private final BlockPos sectionOrigin;
    private final List<AdditionalSectionRenderer> renderers = new ArrayList<>();

    public AddSectionGeometryEvent(BlockPos sectionOrigin, Level level) {
        this.level = level;
        this.sectionOrigin = sectionOrigin;
    }

    public AddSectionGeometryEvent(Level level, BlockPos sectionOrigin) {
        this(sectionOrigin, level);
    }

    public Level getLevel() {
        return level;
    }

    public BlockPos getSectionOrigin() {
        return sectionOrigin;
    }

    public void addRenderer(AdditionalSectionRenderer renderer) {
        if (renderer != null) {
            renderers.add(renderer);
        }
    }

    public List<AdditionalSectionRenderer> getRenderers() {
        return renderers;
    }

    public List<AdditionalSectionRenderer> getAdditionalRenderers() {
        return renderers;
    }

    @FunctionalInterface
    public interface AdditionalSectionRenderer {
        void render(SectionRenderingContext context);
    }

    /** Rendering context handed to {@link AdditionalSectionRenderer}. */
    public static final class SectionRenderingContext {

        private final Function<RenderType, VertexConsumer> getOrCreateLayer;
        private final BlockAndTintGetter region;
        private final PoseStack poseStack;

        public SectionRenderingContext(Function<RenderType, VertexConsumer> getOrCreateLayer,
                                       BlockAndTintGetter region, PoseStack poseStack) {
            this.getOrCreateLayer = getOrCreateLayer;
            this.region = region;
            this.poseStack = poseStack;
        }

        public SectionRenderingContext(BlockAndTintGetter region) {
            this(type -> null, region, new PoseStack());
        }

        public VertexConsumer getOrCreateChunkBuffer(RenderType type) {
            return getOrCreateLayer == null ? null : getOrCreateLayer.apply(type);
        }

        public QuadLighter getQuadLighter(boolean smooth) {
            return new QuadLighter() {
            };
        }

        public PoseStack getPoseStack() {
            return poseStack;
        }

        public BlockAndTintGetter getRegion() {
            return region;
        }
    }
}
