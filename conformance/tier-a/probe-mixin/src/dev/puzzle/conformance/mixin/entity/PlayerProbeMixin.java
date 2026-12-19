/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.mixin.entity;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Injector coverage: {@link Accessor}, {@link Invoker}, {@link Redirect}, {@link ModifyArg},
 * {@link ModifyVariable}, {@link ModifyConstant}.
 *
 * <p>Every injection point was resolved against the 1.21.1 Mojmap game bytecode: targets are
 * members/invocations that actually exist on {@link Player} (or its inherited methods). No
 * injector shares a target instruction with {@code ExtrasProbeMixin}.</p>
 */
@Mixin(Player.class)
public abstract class PlayerProbeMixin {

    /** {@code inventory} is a real {@link Inventory} field on {@link Player}. */
    @Accessor("inventory")
    public abstract Inventory conformance$inventory();

    /** {@code dropEquipment()} is the protected {@link Player} equipment drop hook. */
    @Invoker("dropEquipment")
    public abstract void conformance$dropEquipment();

    /** Redirect the {@code isSleeping()} poll inside {@link Player#tick()}. */
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isSleeping()Z"))
    private boolean conformance$redirectSleeping(Player instance) {
        return false;
    }

    /**
     * Rewrite the pickup-delay argument passed to {@code ItemEntity.setPickUpDelay(int)} inside
     * the three-argument {@code drop(ItemStack, boolean, boolean)} overload.
     */
    @ModifyArg(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/item/ItemEntity;setPickUpDelay(I)V"),
            index = 0)
    private int conformance$modifyPickupDelay(int delay) {
        return Math.max(delay, 10);
    }

    /** Capture the first {@link ItemStack} parameter at HEAD of the three-argument drop. */
    @ModifyVariable(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), ordinal = 0)
    private ItemStack conformance$modifyStack(ItemStack value) {
        return value;
    }

    /** Rewrite the {@code 40} pickup-delay constant in the three-argument drop. */
    @ModifyConstant(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            constant = @Constant(intValue = 40))
    private int conformance$modifyPickupConstant(int constant) {
        return constant;
    }
}
