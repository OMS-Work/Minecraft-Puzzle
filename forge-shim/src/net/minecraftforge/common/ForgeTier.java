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
