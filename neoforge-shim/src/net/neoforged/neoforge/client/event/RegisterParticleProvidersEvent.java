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
package net.neoforged.neoforge.client.event;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Particle provider registration event. */
public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {

    private final ParticleEngine engine;

    public RegisterParticleProvidersEvent(ParticleEngine engine) {
        this.engine = engine;
    }

    public RegisterParticleProvidersEvent() {
        this(ClientRegistrationDriver.particleEngine());
    }

    public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
        ClientRegistrationDriver.registerParticle(engine, type, provider);
    }

    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> type, ParticleProvider<T> provider) {
        ClientRegistrationDriver.registerParticle(engine, type, provider);
    }

    public <T extends ParticleOptions> void registerSprite(ParticleType<T> type, ParticleProvider.Sprite<T> sprite) {
        ClientRegistrationDriver.registerParticleSprite(engine, type, sprite);
    }

    /** NeoForge passes a {@code ParticleEngine.SpriteParticleRegistration<T>}; that nested type is package-private in the Mojang jar, so the descriptor is rewritten at load time by {@code… */
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type, Object spriteSet) {
        ClientRegistrationDriver.registerParticleSpriteSet(engine, type, spriteSet);
    }
}
