/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.emi.trinkets.api;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Minimal Trinkets trinket contract used by accessory mods. */
public interface Trinket {
    default void tick(ItemStack stack, SlotReference slot, LivingEntity entity) {
    }

    default void onEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
    }

    default void onUnequip(ItemStack stack, SlotReference slot, LivingEntity entity) {
    }

    default boolean canEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
        return true;
    }
}
