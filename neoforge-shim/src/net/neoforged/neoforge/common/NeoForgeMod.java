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

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Minimal NeoForgeMod marker class used for linking. */
public final class NeoForgeMod {

    public static final String MOD_ID = "neoforge";

    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, MOD_ID);

    /** NeoForge's additional player attribute (mods such as Artifacts read it directly). */
    public static final net.minecraft.core.Holder<Attribute> SWIM_SPEED =
            ATTRIBUTES.register("swim_speed",
                    () -> new RangedAttribute("neoforge.swim_speed", 1.0, 0.0, 1024.0).setSyncable(true));

    /** Creative flight toggle attribute (mods check its value to allow abilitiy flight). */
    public static final net.minecraft.core.Holder<Attribute> CREATIVE_FLIGHT =
            ATTRIBUTES.register("creative_flight",
                    () -> new RangedAttribute("neoforge.creative_flight", 0.0, 0.0, 1.0).setSyncable(true));

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final DeferredRegister<net.neoforged.neoforge.common.crafting.IngredientType<?>> INGREDIENT_TYPES =
            DeferredRegister.create((net.minecraft.resources.ResourceKey) net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.INGREDIENT_TYPES, MOD_ID);

    public static final DeferredHolder<net.neoforged.neoforge.common.crafting.IngredientType<?>, net.neoforged.neoforge.common.crafting.IngredientType<?>> COMPOUND_INGREDIENT_TYPE =
            INGREDIENT_TYPES.register("compound", () -> new net.neoforged.neoforge.common.crafting.IngredientType<>(
                    net.neoforged.neoforge.common.crafting.CompoundIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.common.crafting.IngredientType<?>, net.neoforged.neoforge.common.crafting.IngredientType<?>> DATA_COMPONENT_INGREDIENT_TYPE =
            INGREDIENT_TYPES.register("components", () -> new net.neoforged.neoforge.common.crafting.IngredientType<>(
                    net.neoforged.neoforge.common.crafting.DataComponentIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.common.crafting.IngredientType<?>, net.neoforged.neoforge.common.crafting.IngredientType<?>> DIFFERENCE_INGREDIENT_TYPE =
            INGREDIENT_TYPES.register("difference", () -> new net.neoforged.neoforge.common.crafting.IngredientType<>(
                    net.neoforged.neoforge.common.crafting.DifferenceIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.common.crafting.IngredientType<?>, net.neoforged.neoforge.common.crafting.IngredientType<?>> INTERSECTION_INGREDIENT_TYPE =
            INGREDIENT_TYPES.register("intersection", () -> new net.neoforged.neoforge.common.crafting.IngredientType<>(
                    net.neoforged.neoforge.common.crafting.IntersectionIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.common.crafting.IngredientType<?>, net.neoforged.neoforge.common.crafting.IngredientType<?>> BLOCK_TAG_INGREDIENT =
            INGREDIENT_TYPES.register("block_tag", () -> new net.neoforged.neoforge.common.crafting.IngredientType<>(
                    net.neoforged.neoforge.common.crafting.BlockTagIngredient.CODEC));

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final DeferredRegister<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> FLUID_INGREDIENT_TYPES =
            DeferredRegister.create((net.minecraft.resources.ResourceKey) net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_INGREDIENT_TYPES, MOD_ID);

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> SINGLE_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("single", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.SingleFluidIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> TAG_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("tag", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.TagFluidIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> EMPTY_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("empty", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.EmptyFluidIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> COMPOUND_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("compound", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.CompoundFluidIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> DATA_COMPONENT_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("components", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.DataComponentFluidIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> DIFFERENCE_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("difference", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.DifferenceFluidIngredient.CODEC));

    public static final DeferredHolder<net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>, net.neoforged.neoforge.fluids.crafting.FluidIngredientType<?>> INTERSECTION_FLUID_INGREDIENT_TYPE =
            FLUID_INGREDIENT_TYPES.register("intersection", () -> new net.neoforged.neoforge.fluids.crafting.FluidIngredientType<>(
                    net.neoforged.neoforge.fluids.crafting.IntersectionFluidIngredient.CODEC));

    private static final DeferredRegister<net.neoforged.neoforge.fluids.FluidType> FLUID_TYPES =
            DeferredRegister.create((net.minecraft.resources.ResourceKey) net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES, MOD_ID);

    public static final net.minecraft.core.Holder<net.neoforged.neoforge.fluids.FluidType> EMPTY_TYPE =
            FLUID_TYPES.register("empty", () -> new net.neoforged.neoforge.fluids.FluidType(
                    new net.neoforged.neoforge.fluids.FluidType.Properties()));

    public static final net.minecraft.core.Holder<net.neoforged.neoforge.fluids.FluidType> LAVA_TYPE =
            FLUID_TYPES.register("lava", () -> new net.neoforged.neoforge.fluids.FluidType(
                    new net.neoforged.neoforge.fluids.FluidType.Properties()));

    public static final net.minecraft.core.Holder<net.neoforged.neoforge.fluids.FluidType> WATER_TYPE = EMPTY_TYPE;

    public static final DeferredHolder<net.neoforged.neoforge.fluids.FluidType, net.neoforged.neoforge.fluids.FluidType> MILK =
            FLUID_TYPES.register("milk", () -> new net.neoforged.neoforge.fluids.FluidType(
                    new net.neoforged.neoforge.fluids.FluidType.Properties()));

    private NeoForgeMod() {
    }

    public static void enableMilkFluid() {
    }
}
