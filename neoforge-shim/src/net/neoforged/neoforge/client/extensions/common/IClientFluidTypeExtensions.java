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
package net.neoforged.neoforge.client.extensions.common;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector3f;

/** Client fluid type extensions, mirroring NeoForge 21.1's client API. */
public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {
    };

    static IClientFluidTypeExtensions of(FluidState state) {
        return of(ClientExtensionsRegistry.fluidType(state.getType()));
    }

    static IClientFluidTypeExtensions of(Fluid fluid) {
        return of(ClientExtensionsRegistry.fluidType(fluid));
    }

    static IClientFluidTypeExtensions of(FluidType type) {
        return ClientExtensionsRegistry.fluid(type);
    }

    default int getTintColor() {
        return -1;
    }

    default ResourceLocation getStillTexture() {
        return null;
    }

    default ResourceLocation getFlowingTexture() {
        return null;
    }

    default ResourceLocation getOverlayTexture() {
        return null;
    }

    default ResourceLocation getRenderOverlayTexture(Minecraft minecraft) {
        return null;
    }

    default void renderOverlay(Minecraft minecraft, PoseStack poseStack) {
    }

    default Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level,
                                    int renderDistance, float darkenWorldAmount, Vector3f color) {
        return color;
    }

    default void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                 float partialTick, float nearDistance, float farDistance,
                                 FogShape shape) {
    }

    default ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getStillTexture();
    }

    default ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getFlowingTexture();
    }

    default ResourceLocation getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getOverlayTexture();
    }

    default int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getTintColor();
    }

    default int getTintColor(FluidStack stack) {
        return getTintColor();
    }

    default ResourceLocation getStillTexture(FluidStack stack) {
        return getStillTexture();
    }

    default ResourceLocation getFlowingTexture(FluidStack stack) {
        return getFlowingTexture();
    }

    default ResourceLocation getOverlayTexture(FluidStack stack) {
        return getOverlayTexture();
    }

    default boolean renderFluid(FluidState state, BlockAndTintGetter getter, BlockPos pos,
                                VertexConsumer consumer, net.minecraft.world.level.block.state.BlockState blockState) {
        return false;
    }
}
