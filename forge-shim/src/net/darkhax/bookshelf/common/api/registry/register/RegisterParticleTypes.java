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
