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

/** Fired before a full-screen block overlay (fire, water, ...) is rendered. */
public class RenderBlockScreenEffectEvent extends Event {

    public enum OverlayType {
        FIRE,
        BLOCK,
        WATER
    }

    private final Player player;
    private final PoseStack poseStack;
    private final MultiBufferSource bufferSource;
    private final OverlayType overlayType;
    private final int packedLight;

    public RenderBlockScreenEffectEvent(Player player, PoseStack poseStack,
                                        MultiBufferSource bufferSource, OverlayType overlayType,
                                        int packedLight) {
        this.player = player;
        this.poseStack = poseStack;
        this.bufferSource = bufferSource;
        this.overlayType = overlayType;
        this.packedLight = packedLight;
    }

    public Player getPlayer() {
        return player;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public MultiBufferSource getBufferSource() {
        return bufferSource;
    }

    public OverlayType getOverlayType() {
        return overlayType;
    }

    public int getPackedLight() {
        return packedLight;
    }
}
