/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** Simple tier implementation for modded tools. */
public class SimpleTier implements Tier {

    private final int uses;
    private final float speed;
    private final float attackDamage;
    private final int level;
    private final int enchantmentValue;
    private final TagKey<Block> incorrectBlocks;
    private final TagKey<Block> correctBlocks;
    private final java.util.function.Supplier<Ingredient> repairIngredient;

    public SimpleTier(TagKey<Block> incorrectBlocks, int uses, float speed, float attackDamage,
                      int enchantmentValue, java.util.function.Supplier<Ingredient> repairIngredient) {
        this(3, uses, speed, attackDamage, enchantmentValue, incorrectBlocks, repairIngredient);
    }

    public SimpleTier(int level, int uses, float speed, float attackDamage, int enchantmentValue,
                      TagKey<Block> incorrectBlocks, java.util.function.Supplier<Ingredient> repairIngredient) {
        this(level, uses, speed, attackDamage, enchantmentValue, incorrectBlocks, null, repairIngredient);
    }

    public SimpleTier(int level, int uses, float speed, float attackDamage, int enchantmentValue,
                      TagKey<Block> incorrectBlocks, TagKey<Block> correctBlocks,
                      java.util.function.Supplier<Ingredient> repairIngredient) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.attackDamage = attackDamage;
        this.enchantmentValue = enchantmentValue;
        this.incorrectBlocks = incorrectBlocks;
        this.correctBlocks = correctBlocks;
        this.repairIngredient = repairIngredient;
    }

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return speed;
    }

    @Override
    public float getAttackDamageBonus() {
        return attackDamage;
    }

    @Override
    public TagKey<Block> getIncorrectBlocksForDrops() {
        return incorrectBlocks;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient == null ? Ingredient.EMPTY : repairIngredient.get();
    }
}
