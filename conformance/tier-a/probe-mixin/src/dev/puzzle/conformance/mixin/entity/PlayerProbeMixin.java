/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.mixin.entity;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Injector coverage: {@link Redirect}, {@link ModifyArg}, {@link ModifyVariable},
 * {@link ModifyConstant}, {@link Accessor}, {@link Invoker}.
 */
@Mixin(Player.class)
public abstract class PlayerProbeMixin {

    @Accessor("score")
    public abstract int conformance$score();

    @Invoker("drop")
    public abstract ItemEntity conformance$drop(boolean includeRandomly);

    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isShiftKeyDown()Z"))
    private boolean conformance$redirectSneak(Player instance) {
        return false;
    }

    @ModifyArg(method = "drop", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;setDefaultPickUpDelay()V"), index = 0)
    private int conformance$modifyPickupDelay(int delay) {
        return Math.max(delay, 10);
    }

    @ModifyVariable(method = "tick", at = @At("HEAD"), ordinal = 0, name = "i")
    private int conformance$modifyLocal(int value) {
        return value;
    }

    @ModifyConstant(method = "getScore", constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 0))
    private int conformance$zeroConstant(int constant) {
        return constant;
    }
}
