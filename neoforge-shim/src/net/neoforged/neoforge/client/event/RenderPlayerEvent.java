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
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;

/** Player render events. */
public class RenderPlayerEvent extends Event {

    private final Player player;

    public RenderPlayerEvent(Player player, float partialTick, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight) {
        this.player = player;
    }

    public Player getEntity() {
        return player;
    }

    public static class Pre extends RenderPlayerEvent {
        public Pre(Player player, float partialTick, PoseStack poseStack,
                   MultiBufferSource bufferSource, int packedLight) {
            super(player, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    public static class Post extends RenderPlayerEvent {
        public Post(Player player, float partialTick, PoseStack poseStack,
                    MultiBufferSource bufferSource, int packedLight) {
            super(player, partialTick, poseStack, bufferSource, packedLight);
        }
    }
}
