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
