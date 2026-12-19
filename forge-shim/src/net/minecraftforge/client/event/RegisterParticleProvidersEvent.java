/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.client.event;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Particle provider registration event (1.21.1 shape).
 *
 * <p>{@link ParticleType}s are registered during the registry phase as usual; this event is only
 * for the {@link ParticleProvider}s. Registration bookkeeping is delegated to the Puzzle NeoForge
 * shim {@code net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent}, whose particle
 * engine registration path is mirrored by {@code ParticleEngineCompat}. The event is posted to
 * each Forge mod bus from the client setup window in {@code ForgeLifecycleDriver.postClientSetup()}.</p>
 */
public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {

    private final net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent delegate;

    /** Constructs the event; the delegate resolves the particle engine from the client registration driver. */
    public RegisterParticleProvidersEvent() {
        this.delegate = new net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent();
    }

    /**
     * Constructs the event against the given particle engine, matching the reference Forge
     * constructor. A {@code null} engine is tolerated: the delegate's registration methods no-op.
     */
    public RegisterParticleProvidersEvent(ParticleEngine particleEngine) {
        this.delegate = new net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent(particleEngine);
    }

    /** Registers a provider for a non-json-based particle type. */
    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> type,
            ParticleProvider<T> provider) {
        delegate.registerSpecial(type, provider);
    }

    /** Registers a provider for a json-based particle type with a single texture. */
    public <T extends ParticleOptions> void registerSprite(ParticleType<T> type,
            ParticleProvider.Sprite<T> sprite) {
        delegate.registerSprite(type, sprite);
    }

    /**
     * Registers a provider for a json-based particle type. The nested
     * {@code ParticleEngine.SpriteParticleRegistration} type is package-private in the Mojang jar,
     * so the argument is exposed as an {@link Object} and the descriptor is rewritten by the
     * existing compat patch.
     */
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type, Object spriteSet) {
        delegate.registerSpriteSet(type, spriteSet);
    }

    /** Registers a particle provider for the given particle type. */
    public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
        delegate.register(type, provider);
    }
}
