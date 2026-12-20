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
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.impl.ForgeClientEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Consumer;

/**
 * Fires Forge's {@code ScreenEvent.Init.Pre} / {@code ScreenEvent.Init.Post} around
 * {@link Screen#init(Minecraft, int, int)}.
 *
 * <p>{@code Screen.rebuildWidgets()} also routes through this entry point, matching Forge's
 * behaviour. The listener list exposed to the event is the screen's {@code children} list; add /
 * remove consumers operate on that same list.</p>
 */
@Mixin(Screen.class)
public abstract class ForgeScreenInitMixin {

    @Shadow
    @Final
    private List<GuiEventListener> children;

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("HEAD"))
    private void puzzle$screenInitPre(Minecraft minecraft, int width, int height, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        Consumer<GuiEventListener> add = this.children::add;
        Consumer<GuiEventListener> remove = this.children::remove;
        ForgeClientEvents.screenInitPre(screen, this.children, add, remove);
    }

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("RETURN"))
    private void puzzle$screenInitPost(Minecraft minecraft, int width, int height, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        Consumer<GuiEventListener> add = this.children::add;
        Consumer<GuiEventListener> remove = this.children::remove;
        ForgeClientEvents.screenInitPost(screen, this.children, add, remove);
    }
}
