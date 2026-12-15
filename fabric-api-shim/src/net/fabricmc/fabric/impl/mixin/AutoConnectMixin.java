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
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds the client tick into the debug auto-connect helper. */
@Mixin(Minecraft.class)
public abstract class AutoConnectMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void puzzle$autoConnect(CallbackInfo ci) {
        AutoConnect.tick((Minecraft) (Object) this);
    }
}
