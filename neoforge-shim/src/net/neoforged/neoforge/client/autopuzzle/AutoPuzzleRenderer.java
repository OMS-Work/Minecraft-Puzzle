/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.autopuzzle;

import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the AUTO Puzzle route in the world, Baritone style: a bright line that walks the player
 * through every planned node.
 */
public final class AutoPuzzleRenderer {

    private AutoPuzzleRenderer() {
    }

    public static void render() {
        if (!AutoPuzzle.enabled()) {
            return;
        }
        List<BlockPos> path = AutoPuzzle.currentPath();
        if (path.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        BlockPos previous = null;
        for (int i = 0; i < path.size(); i++) {
            BlockPos node = path.get(i);
            float t = path.size() <= 1 ? 0.0F : (float) i / (float) (path.size() - 1);
            float red = 0.2F + 0.6F * t;
            float green = 0.9F - 0.4F * t;
            float blue = 1.0F;
            if (previous != null) {
                line(buffer, previous, node, camera, red, green, blue);
            }
            previous = node;
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void line(BufferBuilder buffer, BlockPos from, BlockPos to, Vec3 camera,
                             float red, float green, float blue) {
        float x1 = (float) (from.getX() + 0.5 - camera.x);
        float y1 = (float) (from.getY() + 1.05 - camera.y);
        float z1 = (float) (from.getZ() + 0.5 - camera.z);
        float x2 = (float) (to.getX() + 0.5 - camera.x);
        float y2 = (float) (to.getY() + 1.05 - camera.y);
        float z2 = (float) (to.getZ() + 0.5 - camera.z);
        buffer.addVertex(new Matrix4f(), x1, y1, z1).setColor(red, green, blue, 0.85F);
        buffer.addVertex(new Matrix4f(), x2, y2, z2).setColor(red, green, blue, 0.85F);
    }
}
