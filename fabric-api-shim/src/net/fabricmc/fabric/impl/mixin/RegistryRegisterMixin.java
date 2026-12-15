/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.mixin;

import net.fabricmc.fabric.impl.registry.EarlyRegistryQueue;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts {@code Registry.register} calls made before vanilla bootstrapped its registries and
 * replays them right before the freeze. Without this, Fabric mods registering blocks/items during
 * their initialiser get "Not bootstrapped" and abort.
 */
@Mixin(Registry.class)
public interface RegistryRegisterMixin {

    @Inject(method = "register(Lnet/minecraft/core/Registry;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/Object;)Ljava/lang/Object;",
            at = @At("HEAD"), cancellable = true)
    private static void puzzle$queueEarlyRegistration(Registry<Object> registry, ResourceLocation id,
                                                      Object value, CallbackInfoReturnable<Object> cir) {
        if (!EarlyRegistryQueue.isBootstrapped()) {
            EarlyRegistryQueue.queue(registry, id, value);
            cir.setReturnValue(value);
        }
    }
}
