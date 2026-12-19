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

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.HolderSetCodec;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Arrays;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Fluid ingredient matching fluids with required data components. */
public class DataComponentFluidIngredient extends FluidIngredient {
    public static final MapCodec<DataComponentFluidIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            HolderSetCodec.create(Registries.FLUID, BuiltInRegistries.FLUID.holderByNameCodec(), false)
                    .fieldOf("fluids").forGetter(DataComponentFluidIngredient::fluids),
            DataComponentPredicate.CODEC.fieldOf("components").forGetter(DataComponentFluidIngredient::components),
            Codec.BOOL.optionalFieldOf("strict", false).forGetter(DataComponentFluidIngredient::isStrict)
    ).apply(i, DataComponentFluidIngredient::new));

    private final HolderSet<Fluid> fluids;
    private final DataComponentPredicate components;
    private final boolean strict;
    private final FluidStack[] stacks;

    public DataComponentFluidIngredient(HolderSet<Fluid> fluids, DataComponentPredicate components, boolean strict) {
        this.fluids = fluids;
        this.components = components;
        this.strict = strict;
        this.stacks = fluids.stream()
                .map(holder -> new FluidStack(holder, 1000, components.asPatch()))
                .toArray(FluidStack[]::new);
    }

    @Override
    public boolean test(FluidStack stack) {
        if (strict) {
            for (FluidStack expected : stacks) {
                if (FluidStack.isSameFluidSameComponents(stack, expected)) {
                    return true;
                }
            }
            return false;
        }
        return fluids.contains(stack.getFluidHolder()) && components.test(stack);
    }

    @Override
    protected Stream<FluidStack> generateStacks() {
        return Stream.of(stacks);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public FluidIngredientType<?> getType() {
        return NeoForgeMod.DATA_COMPONENT_FLUID_INGREDIENT_TYPE.get();
    }

    @Override
    public int hashCode() {
        int result = fluids.hashCode();
        result = 31 * result + components.hashCode();
        result = 31 * result + Boolean.hashCode(strict);
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DataComponentFluidIngredient ingredient
                && fluids.equals(ingredient.fluids)
                && components.equals(ingredient.components)
                && strict == ingredient.strict;
    }

    public HolderSet<Fluid> fluids() {
        return fluids;
    }

    public DataComponentPredicate components() {
        return components;
    }

    public boolean isStrict() {
        return strict;
    }

    public static FluidIngredient of(boolean strict, FluidStack stack) {
        return of(strict, stack.getComponents(), stack.getFluidHolder());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> FluidIngredient of(boolean strict, DataComponentType<? super T> type, T value,
                                          Fluid... fluids) {
        DataComponentMap.Builder builder = DataComponentMap.builder();
        builder.set((DataComponentType) type, value);
        return of(strict, builder.build(), fluids);
    }

    public static <T> FluidIngredient of(boolean strict, Supplier<? extends DataComponentType<? super T>> type, T value,
                                          Fluid... fluids) {
        return of(strict, type.get(), value, fluids);
    }

    public static FluidIngredient of(boolean strict, DataComponentMap components, Fluid... fluids) {
        return of(strict, components, HolderSet.direct(fluid -> fluid.builtInRegistryHolder(), fluids));
    }

    @SafeVarargs
    public static FluidIngredient of(boolean strict, DataComponentMap components, Holder<Fluid>... fluids) {
        return of(strict, components, HolderSet.direct(fluids));
    }

    public static FluidIngredient of(boolean strict, DataComponentMap components, HolderSet<Fluid> fluids) {
        return new DataComponentFluidIngredient(fluids, DataComponentPredicate.allOf(components), strict);
    }

    @SafeVarargs
    public static FluidIngredient of(boolean strict, DataComponentPredicate components, Holder<Fluid>... fluids) {
        return of(strict, components, HolderSet.direct(fluids));
    }

    public static FluidIngredient of(boolean strict, DataComponentPredicate components, Fluid... fluids) {
        return of(strict, components, HolderSet.direct(fluid -> fluid.builtInRegistryHolder(), fluids));
    }

    public static FluidIngredient of(boolean strict, DataComponentPredicate components, HolderSet<Fluid> fluids) {
        return new DataComponentFluidIngredient(fluids, components, strict);
    }
}
