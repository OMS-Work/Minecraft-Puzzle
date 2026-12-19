/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires Forge's {@code ScreenEvent.Render.Pre} / {@code ScreenEvent.Render.Post} around
 * {@link Screen#render(GuiGraphics, int, int, float)}.
 *
 * <p>The helpers are gated on the listener count: with no listener registered the pose, graphics
 * and screen are left exactly as vanilla found them, so rendering behaviour is unchanged.</p>
 */
@Mixin(Screen.class)
public abstract class ForgeScreenRenderMixin {

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"))
    private void puzzle$screenRenderPre(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
                                         CallbackInfo ci) {
        ForgeClientEvents.screenRenderPre((Screen) (Object) this, graphics, mouseX, mouseY, partialTick);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("RETURN"))
    private void puzzle$screenRenderPost(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
                                         CallbackInfo ci) {
        ForgeClientEvents.screenRenderPost((Screen) (Object) this, graphics, mouseX, mouseY, partialTick);
    }
}
