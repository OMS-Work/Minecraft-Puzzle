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
