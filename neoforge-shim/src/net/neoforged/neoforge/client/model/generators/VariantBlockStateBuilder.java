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
