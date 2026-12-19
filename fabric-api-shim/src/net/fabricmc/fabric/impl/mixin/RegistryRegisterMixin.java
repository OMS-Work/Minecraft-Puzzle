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

import net.fabricmc.fabric.impl.registry.EarlyRegistryQueue;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Intercepts {@code Registry.register} calls made before vanilla bootstrapped its registries and replays them right before the freeze. */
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
