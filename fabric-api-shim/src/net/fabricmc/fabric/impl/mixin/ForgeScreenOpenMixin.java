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
