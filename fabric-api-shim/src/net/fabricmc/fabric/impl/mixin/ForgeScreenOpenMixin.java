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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fires Forge's {@code ScreenEvent.Opening} and applies a listener replacement screen. */
@Mixin(Minecraft.class)
public abstract class ForgeScreenOpenMixin {

    @Shadow
    public Screen screen;

    /**
     * Posts the opening event. When it is canceled the vanilla {@code setScreen} body is
     * prevented; when a listener swapped the screen, the replacement is stashed on the bridge and
     * applied by the companion {@link #puzzle$replaceOpening(Screen)} argument rewrite.
     */
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void puzzle$screenOpening(Screen newScreen, CallbackInfo ci) {
        // A null target closes the current screen; it goes through the vanilla body untouched,
        // exactly like vanilla. The bridge also returns null for a canceled opening, so the null
        // guard must run before the bridge call.
        if (newScreen == null) {
            return;
        }
        Screen replacement = ForgeClientEvents.screenOpening(this.screen, newScreen);
        if (replacement == null) {
            ci.cancel();
        }
    }

    /**
     * Rewrites the {@code newScreen} argument with the event's replacement when a listener called
     * {@code setNewScreen}. A plain HEAD inject cannot mutate the incoming argument, so the
     * replacement is applied here through the bridge's stashed result.
     */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), index = 1)
    private Screen puzzle$replaceOpening(Screen original) {
        return ForgeClientEvents.openingReplacement(original);
    }
}
