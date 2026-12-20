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
