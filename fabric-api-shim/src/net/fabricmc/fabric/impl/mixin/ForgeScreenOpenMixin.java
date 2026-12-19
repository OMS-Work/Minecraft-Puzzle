/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires Forge's {@code ScreenEvent.Opening} at the head of {@link Minecraft#setScreen(Screen)}.
 *
 * <p>When the event is cancelled the vanilla body is skipped so the previous screen stays open.
 * The helper returns the (possibly listener-swapped) screen to open; the HEAD injector cannot
 * rewrite the incoming argument, so a listener's {@code setNewScreen} replacement is currently
 * not written back (see {@link ForgeClientEvents#screenOpening}). With no listener registered the
 * helper returns the original screen untouched and vanilla behaves exactly as before.</p>
 */
@Mixin(Minecraft.class)
public abstract class ForgeScreenOpenMixin {

    @Shadow
    public Screen screen;

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"),
            cancellable = true)
    private void puzzle$screenOpening(Screen newScreen, CallbackInfo ci) {
        // Vanilla fires Opening only for a non-null target; a null target closes the current screen
        // and must go through the vanilla body untouched.
        if (newScreen == null) {
            return;
        }
        Screen result = ForgeClientEvents.screenOpening(this.screen, newScreen);
        if (result == null) {
            ci.cancel();
        }
    }
}
