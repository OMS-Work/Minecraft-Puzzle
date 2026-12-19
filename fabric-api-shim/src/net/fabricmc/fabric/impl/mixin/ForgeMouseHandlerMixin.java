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

import net.minecraft.client.MouseHandler;
import net.minecraftforge.impl.ForgeInputEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires Forge's {@code InputEvent.MouseButton.Pre}/{@code Post} around
 * {@code MouseHandler#onPress}, matching the method Forge patches. Cancelling {@code Pre} skips
 * the vanilla mouse button handling.
 */
@Mixin(MouseHandler.class)
public abstract class ForgeMouseHandlerMixin {

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void puzzle$forgeMouseButtonPre(long window, int button, int action, int modifiers,
                                           CallbackInfo ci) {
        if (ForgeInputEvents.mouseButtonPre(button, action, modifiers)) {
            ci.cancel();
        }
    }

    @Inject(method = "onPress", at = @At("RETURN"))
    private void puzzle$forgeMouseButtonPost(long window, int button, int action, int modifiers,
                                            CallbackInfo ci) {
        ForgeInputEvents.mouseButtonPost(button, action, modifiers);
    }
}
