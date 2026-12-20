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
