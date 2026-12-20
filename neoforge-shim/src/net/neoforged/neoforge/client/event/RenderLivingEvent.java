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

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

/** Living render events. */
public class RenderLivingEvent extends Event {

    private final LivingEntity entity;

    public RenderLivingEvent(LivingEntity entity, float partialTick, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight) {
        this.entity = entity;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public static class Pre extends RenderLivingEvent {
        public Pre(LivingEntity entity, float partialTick, PoseStack poseStack,
                   MultiBufferSource bufferSource, int packedLight) {
            super(entity, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    public static class Post extends RenderLivingEvent {
        public Post(LivingEntity entity, float partialTick, PoseStack poseStack,
                    MultiBufferSource bufferSource, int packedLight) {
            super(entity, partialTick, poseStack, bufferSource, packedLight);
        }
    }
}
