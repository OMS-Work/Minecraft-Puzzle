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
package net.neoforged.neoforge.fluids.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Objects;
import java.util.stream.Stream;

/** Fluid ingredient matching base minus subtracted. */
public final class DifferenceFluidIngredient extends FluidIngredient {
    public static final MapCodec<DifferenceFluidIngredient> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    FluidIngredient.CODEC_NON_EMPTY.fieldOf("base").forGetter(DifferenceFluidIngredient::base),
                    FluidIngredient.CODEC_NON_EMPTY.fieldOf("subtracted").forGetter(DifferenceFluidIngredient::subtracted)
            ).apply(instance, DifferenceFluidIngredient::new));

    private final FluidIngredient base;
    private final FluidIngredient subtracted;

    public DifferenceFluidIngredient(FluidIngredient base, FluidIngredient subtracted) {
        this.base = base;
        this.subtracted = subtracted;
    }

    @Override
    public Stream<FluidStack> generateStacks() {
        return base.generateStacks().filter(subtracted.negate());
    }

    @Override
    public boolean test(FluidStack stack) {
        return base.test(stack) && !subtracted.test(stack);
    }

    @Override
    public boolean isSimple() {
        return base.isSimple() && subtracted.isSimple();
    }

    @Override
    public FluidIngredientType<?> getType() {
        return NeoForgeMod.DIFFERENCE_FLUID_INGREDIENT_TYPE.get();
    }

    public static FluidIngredient of(FluidIngredient base, FluidIngredient subtracted) {
        return new DifferenceFluidIngredient(base, subtracted);
    }

    public FluidIngredient base() {
        return base;
    }

    public FluidIngredient subtracted() {
        return subtracted;
    }

    @Override
    public int hashCode() {
        return 31 * base.hashCode() + subtracted.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DifferenceFluidIngredient ingredient
                && base.equals(ingredient.base) && subtracted.equals(ingredient.subtracted);
    }
}
