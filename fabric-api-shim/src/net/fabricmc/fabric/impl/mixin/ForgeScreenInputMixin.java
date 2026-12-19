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

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.impl.ForgeScreenEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fires Forge's {@code ScreenEvent} mouse events for container screens (inventories), whose
 * {@code mouseClicked} / {@code mouseReleased} / {@code mouseDragged} overrides bypass the
 * {@code ContainerEventHandler} default methods patched by {@link ForgeContainerInputMixin}.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class ForgeScreenInputMixin {

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void puzzle$forgeMouseClickedPre(double mouseX, double mouseY, int button,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (ForgeScreenEvents.mouseClickedPre(this, mouseX, mouseY, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("RETURN"))
    private void puzzle$forgeMouseClickedPost(double mouseX, double mouseY, int button,
                                              CallbackInfoReturnable<Boolean> cir) {
        ForgeScreenEvents.mouseClickedPost(this, mouseX, mouseY, button, cir.getReturnValueZ());
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void puzzle$forgeMouseReleasedPre(double mouseX, double mouseY, int button,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (ForgeScreenEvents.mouseReleasedPre(this, mouseX, mouseY, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("RETURN"))
    private void puzzle$forgeMouseReleasedPost(double mouseX, double mouseY, int button,
                                               CallbackInfoReturnable<Boolean> cir) {
        ForgeScreenEvents.mouseReleasedPost(this, mouseX, mouseY, button, cir.getReturnValueZ());
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void puzzle$forgeMouseDraggedPre(double mouseX, double mouseY, int button,
                                             double dragX, double dragY,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (ForgeScreenEvents.mouseDraggedPre(this, mouseX, mouseY, button, dragX, dragY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("RETURN"))
    private void puzzle$forgeMouseDraggedPost(double mouseX, double mouseY, int button,
                                              double dragX, double dragY,
                                              CallbackInfoReturnable<Boolean> cir) {
        ForgeScreenEvents.mouseDraggedPost(this, mouseX, mouseY, button, dragX, dragY);
    }
}
