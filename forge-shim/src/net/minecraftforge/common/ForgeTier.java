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
package net.minecraftforge.common;

import java.util.function.Supplier;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/**
 * Forge helper tier definition for modded tools, implementing {@link Tier}.
 *
 * <p>Mirror of Forge 1.21.1 {@code ForgeTier}: carries tool durability, mining speed, attack
 * damage bonus, enchantment value, the block tags the tier breaks / fails to drop, and a
 * lazily-resolved repair ingredient. Mods construct it to define a custom tool material.</p>
 */
public final class ForgeTier implements Tier {

    private final int uses;
    private final float speed;
    private final float attackDamageBonus;
    private final int enchantmentValue;
    private final TagKey<Block> tag;
    private final Supplier<Ingredient> repairIngredient;
    private final TagKey<Block> incorrectBlocks;

    public ForgeTier(int uses, float speed, float attackDamageBonus, int enchantmentValue,
                     TagKey<Block> tag, Supplier<Ingredient> repairIngredient,
                     TagKey<Block> incorrectBlocks) {
        this.uses = uses;
        this.speed = speed;
        this.attackDamageBonus = attackDamageBonus;
        this.enchantmentValue = enchantmentValue;
        this.tag = tag;
        this.repairIngredient = repairIngredient;
        this.incorrectBlocks = incorrectBlocks;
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
        return attackDamageBonus;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public TagKey<Block> getIncorrectBlocksForDrops() {
        return incorrectBlocks;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient == null ? Ingredient.EMPTY : repairIngredient.get();
    }

    /** The block tag this tier associates with (correct blocks for drops). */
    public TagKey<Block> getTag() {
        return tag;
    }

    @Override
    public String toString() {
        return "ForgeTier[uses=" + uses + ", speed=" + speed + ", attackDamageBonus="
                + attackDamageBonus + ", enchantmentValue=" + enchantmentValue + ", tag=" + tag
                + ", incorrect=" + incorrectBlocks + ", repairIngredient=" + repairIngredient + ']';
    }
}
