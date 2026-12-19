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
