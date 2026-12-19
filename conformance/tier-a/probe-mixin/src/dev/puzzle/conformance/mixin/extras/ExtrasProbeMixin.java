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
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;

/**
 * MixinExtras coverage: {@link Overwrite}, {@link WrapOperation}, {@link ModifyExpressionValue},
 * {@link Local}, {@link Share}.
 */
@Mixin(Player.class)
public abstract class ExtrasProbeMixin {

    @Overwrite
    public int getScore() {
        return 0;
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isShiftKeyDown()Z"))
    private boolean conformance$wrapSneak(Operation<Boolean> operation) {
        return operation.call();
    }

    @ModifyExpressionValue(method = "getScore", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/scores/Scoreboard;getScoreForName(Ljava/lang/String;)I"))
    private int conformance$modifyScore(int original, @Local int localValue,
                                        @Share("probe-state") Object shared) {
        return original + localValue + System.identityHashCode(shared);
    }
}
