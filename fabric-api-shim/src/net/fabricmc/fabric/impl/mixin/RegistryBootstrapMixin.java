/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.neoforged.neoforge.registries.DeferredRegister;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flushes deferred registrations immediately before vanilla freezes its registries. This is the
 * window a real loader uses for registry events; doing it earlier breaks the registry bootstrap.
 */
@Mixin(targets = "net.minecraft.core.registries.BuiltInRegistries")
public abstract class RegistryBootstrapMixin {

    static {
        System.out.println("[Puzzle] RegistryBootstrapMixin loaded");
    }

    @Inject(method = "bootStrap", at = @At("HEAD"))
    private static void puzzle$flushDeferredRegistrations(CallbackInfo ci) {
        if (!dev.puzzle.boot.ModBootstrap.scheduled()) {
            System.out.println("[Puzzle] early registry bootstrap before mod scheduling:");
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            for (int i = 0; i < Math.min(stack.length, 16); i++) {
                System.out.println("    at " + stack[i]);
            }
        }
        dev.puzzle.boot.ModBootstrap.runIfPending();
        net.fabricmc.fabric.impl.registry.EarlyRegistryQueue.flushAll();
        DeferredRegister.flushAll();
    }
}
