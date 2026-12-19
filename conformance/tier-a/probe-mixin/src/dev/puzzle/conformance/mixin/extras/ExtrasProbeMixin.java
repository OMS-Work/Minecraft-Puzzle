/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.mixin.extras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;

/**
 * MixinExtras / Mixin overwrite coverage: {@link Overwrite}, {@link WrapOperation},
 * {@link ModifyExpressionValue}, {@link Local}, {@link Share}.
 *
 * <p>Injection points were resolved against the 1.21.1 Mojmap game bytecode. The overwrite
 * targets a method that carries no other injector; the wrapped operation and expression-value
 * hook attach to invocations that exist in the target method bodies.</p>
 */
@Mixin(Player.class)
public abstract class ExtrasProbeMixin {

    /**
     * Full overwrite of {@link Player#shouldShowName()}. This method carries no other injector,
     * so the replaced body cannot clobber another probe's injection point.
     */
    @Overwrite
    public boolean shouldShowName() {
        return true;
    }

    /** Wrap the {@link FoodData#tick(Player)} call inside {@link Player#tick()}. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/food/FoodData;tick(Lnet/minecraft/world/entity/player/Player;)V"))
    private void conformance$wrapFoodTick(FoodData foodData, Player player, Operation<Void> operation) {
        operation.call(foodData, player);
    }

    /**
     * Rewrite the {@code RandomSource.nextFloat()} result in the three-argument drop, carrying
     * the local {@link ItemEntity} via {@link Local} and a shared slot via {@link Share}.
     */
    @ModifyExpressionValue(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F"))
    private float conformance$modifyNextFloat(float original,
            @Local ItemEntity itemEntity, @Share("probe-state") LocalRef<Object> shared) {
        return original;
    }
}
