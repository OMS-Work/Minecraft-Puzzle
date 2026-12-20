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
package net.fabricmc.fabric.impl.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraftforge.impl.ForgeClientEvents;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires the Forge {@code RenderLevelStageEvent} (AFTER_LEVEL) after {@link LevelRenderer#renderLevel}
 * returns.
 *
 * <p>The RETURN inject runs once per level frame; the bridge posts the AFTER_LEVEL stage with the
 * renderer, camera, matrices and partial tick handed in by vanilla.</p>
 */
@Mixin(LevelRenderer.class)
public abstract class ForgeLevelRenderMixin {

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void puzzle$levelRenderEnd(DeltaTracker tickCounter, boolean renderSky, Camera camera,
                                        GameRenderer gameRenderer, LightTexture lightTexture,
                                        Matrix4f projectionMatrix, Matrix4f modelViewMatrix,
                                        CallbackInfo ci) {
        LevelRenderer renderer = (LevelRenderer) (Object) this;
        ForgeClientEvents.onLevelRender(renderer, camera, tickCounter, projectionMatrix,
                modelViewMatrix);
    }
}
