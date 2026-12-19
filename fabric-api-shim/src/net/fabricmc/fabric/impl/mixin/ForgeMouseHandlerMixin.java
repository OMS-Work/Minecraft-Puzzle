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
