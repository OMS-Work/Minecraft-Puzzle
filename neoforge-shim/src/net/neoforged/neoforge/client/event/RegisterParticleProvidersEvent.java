/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

    /**
     * NeoForge passes a {@code ParticleEngine.SpriteParticleRegistration<T>}; that nested type is
     * package-private in the Mojang jar, so the descriptor is rewritten at load time by
     * {@code ParticleEventSignatureCompat} while this body accepts any registration object.
     */
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type, Object spriteSet) {
        ClientRegistrationDriver.registerParticleSpriteSet(engine, type, spriteSet);
    }
}
