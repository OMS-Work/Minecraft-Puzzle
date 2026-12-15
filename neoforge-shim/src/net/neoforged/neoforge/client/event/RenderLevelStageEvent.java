/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.neoforged.bus.api.Event;
import org.joml.Matrix4f;

/** Fired per level render stage on the forge event bus. */
public abstract class RenderLevelStageEvent extends Event {
    private final Stage stage;
    private final LevelRenderer levelRenderer;
    private final PoseStack poseStack;
    private final Matrix4f modelViewMatrix;
    private final Matrix4f projectionMatrix;
    private final DeltaTracker partialTick;

    public RenderLevelStageEvent(Stage stage, LevelRenderer levelRenderer, PoseStack poseStack,
                                 Matrix4f modelViewMatrix, Matrix4f projectionMatrix, DeltaTracker partialTick) {
        this.stage = stage;
        this.levelRenderer = levelRenderer;
        this.poseStack = poseStack;
        this.modelViewMatrix = modelViewMatrix;
        this.projectionMatrix = projectionMatrix;
        this.partialTick = partialTick;
    }
    public Stage getStage() { return stage; }
    public LevelRenderer getLevelRenderer() { return levelRenderer; }
    public PoseStack getPoseStack() { return poseStack; }
    public Matrix4f getModelViewMatrix() { return modelViewMatrix; }
    public Matrix4f getProjectionMatrix() { return projectionMatrix; }
    public DeltaTracker getPartialTick() { return partialTick; }

    /** Fired on the client mod bus to register custom render stages. */
    public static class RegisterStageEvent extends Event implements net.neoforged.fml.event.IModBusEvent {
    }

    public enum Stage {
        AFTER_SKY, AFTER_SOLID_BLOCKS, AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS, AFTER_CUTOUT_BLOCKS,
        AFTER_ENTITIES, AFTER_BLOCK_ENTITIES, AFTER_TRANSLUCENT_BLOCKS, AFTER_TRIPWIRE_BLOCKS,
        AFTER_PARTICLES, AFTER_WEATHER, AFTER_LEVEL
    }
}
