/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixindemo.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/** Proof that the Mixin engine actually transforms a vanilla class. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    private static final AtomicInteger PUZZLE_TICKS = new AtomicInteger();

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void puzzle$countTicks(BooleanSupplier supplier, CallbackInfo ci) {
        int ticks = PUZZLE_TICKS.incrementAndGet();
        if (ticks % 100 == 0) {
            System.out.println("[Puzzle] mixin hook: MinecraftServer.tickServer reached " + ticks + " ticks");
        }
    }
}
