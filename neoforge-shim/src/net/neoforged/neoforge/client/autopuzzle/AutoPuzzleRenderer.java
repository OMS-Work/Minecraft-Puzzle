/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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

/** Draws the AUTO Puzzle route in the world, Baritone style: a bright line that walks the player through every planned node. */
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
