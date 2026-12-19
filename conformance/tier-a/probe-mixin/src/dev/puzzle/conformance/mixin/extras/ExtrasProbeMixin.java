/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
