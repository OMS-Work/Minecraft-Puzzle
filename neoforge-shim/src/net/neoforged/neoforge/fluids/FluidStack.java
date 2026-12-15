/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids;

import net.minecraft.core.Holder;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Minimal fluid stack: fluid holder + amount, with the common accessors. */
public class FluidStack {

    /** Serialised form used by NeoForge recipes and data maps. */
    public static final com.mojang.serialization.Codec<FluidStack> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
                    net.minecraft.core.registries.BuiltInRegistries.FLUID.byNameCodec()
                            .fieldOf("fluid").forGetter(FluidStack::getFluid),
                    com.mojang.serialization.Codec.INT.fieldOf("amount")
                            .forGetter(FluidStack::getAmount))
                    .apply(instance, FluidStack::new));

    public static final com.mojang.serialization.Codec<FluidStack> OPTIONAL_CODEC = CODEC;

    /** NeoForge helper (upstream keeps the historical typo in the name). */
    public static com.mojang.serialization.MapCodec<FluidStack> lenientOtionalFieldOf(String name) {
        return CODEC.optionalFieldOf(name).xmap(
                optional -> optional.orElse(FluidStack.EMPTY),
                stack -> stack.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(stack));
    }




    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    public static final com.mojang.serialization.Codec<FluidStack> FLUID_NON_EMPTY_CODEC = com.mojang.serialization.Codec.INT.xmap(ignored -> FluidStack.EMPTY, stack -> 0);

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,
            java.util.Optional<FluidStack>> OPTIONAL_STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.unit(java.util.Optional.<FluidStack>empty());

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, FluidStack>
            STREAM_CODEC = net.minecraft.network.codec.StreamCodec.unit(EMPTY);

    private final Holder<Fluid> fluid;
    private int amount;

    public FluidStack(Holder<Fluid> fluid, int amount) {
        this.fluid = fluid;
        this.amount = amount;
    }

    public FluidStack(Fluid fluid, int amount) {
        this(Holder.direct(fluid), amount);
    }

    public boolean isEmpty() {
        return amount <= 0 || fluid == null || fluid.value() == Fluids.EMPTY;
    }

    public Fluid getFluid() {
        return fluid == null ? Fluids.EMPTY : fluid.value();
    }

    public Holder<Fluid> getFluidHolder() {
        return fluid;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public void grow(int amount) {
        this.amount += amount;
    }

    public void shrink(int amount) {
        this.amount -= amount;
    }

    public FluidStack copy() {
        return new FluidStack(fluid, amount);
    }

    public FluidStack copyWithAmount(int newAmount) {
        return new FluidStack(fluid, newAmount);
    }

    public boolean isFluidEqual(FluidStack other) {
        return other != null && getFluid() == other.getFluid();
    }

    @Override
    public String toString() {
        return getFluid() + " x " + amount;
    }

    public static int hashFluidAndComponents(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        return java.util.Objects.hash(stack.getFluid(), stack.getAmount());
    }
}
