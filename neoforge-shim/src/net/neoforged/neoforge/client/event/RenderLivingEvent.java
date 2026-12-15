/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
