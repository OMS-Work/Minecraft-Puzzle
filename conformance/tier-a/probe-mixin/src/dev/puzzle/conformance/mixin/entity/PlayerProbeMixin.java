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
