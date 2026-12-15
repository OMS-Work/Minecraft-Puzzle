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
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

/** Fired before an entity's name tag is rendered; the text is replaceable. */
public class RenderNameTagEvent extends Event {

    private final Entity entity;
    private final Component content;
    private final PoseStack poseStack;
    private final MultiBufferSource bufferSource;
    private final int packedLight;
    private final float partialTick;
    private Component newContent;

    public RenderNameTagEvent(Entity entity, Component content, PoseStack poseStack,
                              MultiBufferSource bufferSource, int packedLight, float partialTick) {
        this.entity = entity;
        this.content = content;
        this.poseStack = poseStack;
        this.bufferSource = bufferSource;
        this.packedLight = packedLight;
        this.partialTick = partialTick;
        this.newContent = content;
    }

    public Entity getEntity() {
        return entity;
    }

    public Component getOriginalContent() {
        return content;
    }

    public Component getContent() {
        return newContent;
    }

    public void setContent(Component content) {
        this.newContent = content;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public MultiBufferSource getBufferSource() {
        return bufferSource;
    }

    public int getPackedLight() {
        return packedLight;
    }

    public float getPartialTick() {
        return partialTick;
    }
}
