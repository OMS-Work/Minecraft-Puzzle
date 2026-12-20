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

import java.util.function.BiConsumer;
import java.util.function.Supplier;

import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;

/**
 * Puzzle fallback for the Bookshelf particle-provider registrar record.
 */
public record RegisterParticleProviders(
        String owner,
        BiConsumer<SimpleParticleType, SimpleParticleProviderBuilder> registerSimple) {

    public void add(Supplier<SimpleParticleType> type, SimpleParticleProviderBuilder builder) {
    }

    public void add(String id, SimpleParticleProviderBuilder builder) {
    }

    public void add(ResourceLocation id, SimpleParticleProviderBuilder builder) {
    }

    public void add(SimpleParticleType type, SimpleParticleProviderBuilder builder) {
    }

    /**
     * Factory that builds a particle provider for a sprite set.
     */
    public interface SimpleParticleProviderBuilder {

        <T extends SpriteSet> ParticleProvider<SimpleParticleType> build(T spriteSet);
    }
}
