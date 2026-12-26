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
package net.neoforged.neoforge.client.model.lighting;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** Minimal no-op lighting helper for custom section geometry. */
public class QuadLighter {
    private final float[] brightness = {1.0F, 1.0F, 1.0F};
    private final int[] lightmap = {0x00F000F0};

    public QuadLighter() {
    }

    public void setup(BlockAndTintGetter level, BlockPos pos, BlockState state) {
    }

    public void reset() {
    }

    public void computeLightingForQuad(BakedQuad quad) {
    }

    public void computeLightingForQuad(int[] vertices, boolean shade) {
    }

    public float[] getComputedBrightness() {
        return brightness;
    }

    public int[] getComputedLightmap() {
        return lightmap;
    }

    public void process(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, int packedLight) {
    }

    public static float calculateShade(float normalX, float normalY, float normalZ, boolean shade) {
        return 1.0F;
    }
}
