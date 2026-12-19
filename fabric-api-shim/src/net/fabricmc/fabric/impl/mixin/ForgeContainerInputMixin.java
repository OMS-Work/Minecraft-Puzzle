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

import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraftforge.impl.ForgeScreenEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fires Forge's {@code ScreenEvent} mouse events for every {@code Screen} that uses the vanilla
 * {@code ContainerEventHandler} default input methods (title screen, options, book screens and
 * the {@code mouseScrolled} path shared by all screens). {@code AbstractContainerScreen}'s own
 * overrides are handled by {@link ForgeScreenInputMixin}; {@code ForgeScreenEvents} drops the
 * nested {@code super} call so each input produces exactly one event pair.
 */
@Mixin(ContainerEventHandler.class)
public interface ForgeContainerInputMixin {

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

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void puzzle$forgeMouseScrolledPre(double mouseX, double mouseY, double deltaX,
                                              double deltaY, CallbackInfoReturnable<Boolean> cir) {
        if (ForgeScreenEvents.mouseScrolledPre(this, mouseX, mouseY, deltaX, deltaY)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseScrolled", at = @At("RETURN"))
    private void puzzle$forgeMouseScrolledPost(double mouseX, double mouseY, double deltaX,
                                               double deltaY, CallbackInfoReturnable<Boolean> cir) {
        ForgeScreenEvents.mouseScrolledPost(this, mouseX, mouseY, deltaX, deltaY);
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void puzzle$forgeKeyReleasedPre(int keyCode, int scanCode, int modifiers,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (ForgeScreenEvents.keyReleasedPre(this, keyCode, scanCode, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "keyReleased", at = @At("RETURN"), cancellable = true)
    private void puzzle$forgeKeyReleasedPost(int keyCode, int scanCode, int modifiers,
                                             CallbackInfoReturnable<Boolean> cir) {
        boolean handled = cir.getReturnValueZ();
        if (ForgeScreenEvents.keyReleasedPost(this, keyCode, scanCode, modifiers, handled)) {
            cir.setReturnValue(true);
        }
    }
}
