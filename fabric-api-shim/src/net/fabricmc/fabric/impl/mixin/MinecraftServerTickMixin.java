/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.fabricmc.fabric.impl.lifecycle.FabricLifecycleHooks;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Internal bridge: turns a vanilla tick into Fabric lifecycle events. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerTickMixin {

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void puzzle$dispatchLifecycle(BooleanSupplier supplier, CallbackInfo ci) {
        FabricLifecycleHooks.onTick((MinecraftServer) (Object) this);
    }
}
