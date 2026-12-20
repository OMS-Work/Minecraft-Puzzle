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
