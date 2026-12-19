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

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires Forge's {@code CustomizeGuiOverlayEvent.Chat} around {@link ChatComponent#render}.
 *
 * <p>HEAD posts the event and, when a listener moved the overlay, pushes a translated pose; RETURN
 * pops that pose. With no listener registered the helpers return without touching the pose, so the
 * render offset stays zero and vanilla behaviour is unchanged.</p>
 */
@Mixin(ChatComponent.class)
public abstract class ForgeChatComponentMixin {

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIIZ)V", at = @At("HEAD"))
    private void puzzle$chatRenderHead(GuiGraphics graphics, int mouseX, int mouseY, int partialTick,
            boolean force, CallbackInfo ci) {
        ForgeClientEvents.onChatRenderStart((ChatComponent) (Object) this, graphics, partialTick);
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIIZ)V", at = @At("RETURN"))
    private void puzzle$chatRenderEnd(GuiGraphics graphics, int mouseX, int mouseY, int partialTick,
            boolean force, CallbackInfo ci) {
        ForgeClientEvents.onChatRenderEnd(graphics);
    }
}
