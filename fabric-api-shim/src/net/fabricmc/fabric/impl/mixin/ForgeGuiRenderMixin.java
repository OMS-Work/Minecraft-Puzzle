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

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires the Forge {@code RenderGuiOverlayEvent.Pre/Post} around {@link Gui#render(GuiGraphics, DeltaTracker)}.
 *
 * <p>HEAD posts the Pre phase, RETURN posts the Post phase; the bridge posts only when a listener
 * is registered, so an unmodded client keeps vanilla behaviour byte-identical.</p>
 */
@Mixin(Gui.class)
public abstract class ForgeGuiRenderMixin {

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"))
    private void puzzle$guiRenderPre(GuiGraphics graphics, DeltaTracker tickCounter, CallbackInfo ci) {
        ForgeClientEvents.onGuiRenderPre(graphics, tickCounter);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("RETURN"))
    private void puzzle$guiRenderPost(GuiGraphics graphics, DeltaTracker tickCounter, CallbackInfo ci) {
        ForgeClientEvents.onGuiRenderPost(graphics, tickCounter);
    }
}
