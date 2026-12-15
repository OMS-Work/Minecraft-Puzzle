/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.fabricmc.fabric.impl.net.AutoConnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Secondary auto-connect trigger: the Minecraft class transform can be aborted by other mods. */
@Mixin(TitleScreen.class)
public abstract class AutoConnectTitleMixin {

    @Inject(method = "init", at = @At("TAIL"))
    private void puzzle$autoConnect(CallbackInfo info) {
        System.out.println("[Puzzle] title-screen auto-connect hook");
        AutoConnect.tick(Minecraft.getInstance());
    }
}
