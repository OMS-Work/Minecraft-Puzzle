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
