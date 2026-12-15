/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.generators;

import java.util.function.Function;

import net.minecraft.world.level.block.state.properties.Property;

/** Builds variant blockstate JSON. */
public class VariantBlockStateBuilder {

    public PartialBlockstate partialState() {
        return new PartialBlockstate();
    }

    public VariantBlockStateBuilder forAllStates(Function<net.minecraft.world.level.block.state.BlockState, ConfiguredModel[]> mapper) {
        return this;
    }

    @SafeVarargs
    public final VariantBlockStateBuilder forAllStatesExcept(
            Function<net.minecraft.world.level.block.state.BlockState, ConfiguredModel[]> mapper, Property<?>... ignored) {
        return this;
    }

    public class PartialBlockstate {

        public PartialBlockstate with(Property<?> property, Comparable<?> value) {
            return this;
        }

        public PartialBlockstate addModels(ConfiguredModel[] models) {
            return this;
        }

        public VariantBlockStateBuilder setModels(ConfiguredModel[] models) {
            return VariantBlockStateBuilder.this;
        }

        public ConfiguredModel.Builder modelForState() {
            return ConfiguredModel.builder();
        }
    }
}
