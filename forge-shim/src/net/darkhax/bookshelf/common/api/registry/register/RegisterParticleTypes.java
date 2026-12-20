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
package net.darkhax.bookshelf.common.api.registry.register;

import java.util.function.BiFunction;
import java.util.function.Supplier;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;

/**
 * Puzzle fallback for the Bookshelf particle-type registrar record.
 */
public record RegisterParticleTypes(
        String owner,
        BiFunction<ResourceLocation, Boolean, Supplier<SimpleParticleType>> typeFactory) {

    public Supplier<SimpleParticleType> addSimple(String id) {
        return null;
    }

    public Supplier<SimpleParticleType> addSimple(ResourceLocation id) {
        return null;
    }

    public Supplier<SimpleParticleType> addSimple(String id, boolean longDistance) {
        return null;
    }

    public Supplier<SimpleParticleType> addSimple(ResourceLocation id, boolean longDistance) {
        return null;
    }
}
