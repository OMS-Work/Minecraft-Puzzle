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
