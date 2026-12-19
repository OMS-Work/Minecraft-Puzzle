/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.common.capabilities;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.lifecycle.ModLifecycleEvent;

import java.util.Collection;

/**
 * Mod-bus lifecycle event for capability registration (Forge 1.21.1 shape; ADR-0003 阶段 E).
 *
 * <p>Posted to every Forge mod bus by the FML lifecycle driver, before {@code FMLCommonSetupEvent}.
 * Mods register their {@link Capability} tokens here; the registration delegates straight to
 * {@link CapabilityManager}. The event extends {@link ModLifecycleEvent} so it follows the mod-bus
 * dispatch path (the same lifecycle base as {@code FMLCommonSetupEvent}).</p>
 */
public class RegisterCapabilitiesEvent extends ModLifecycleEvent {

    public RegisterCapabilitiesEvent(ModContainer container) {
        super(container);
    }

    /**
     * Register a capability without a held default instance.
     *
     * @param type     capability instance type
     * @param name     capability name (non-blank)
     * @param provider provider supplying instances on demand
     * @return the registered capability handle
     */
    public <T> Capability<T> register(Class<T> type, String name, ICapabilityProvider provider) {
        return CapabilityManager.register(type, name, provider);
    }

    /**
     * Register a capability with an optional default instance.
     *
     * @param type           capability instance type
     * @param name           capability name (non-blank)
     * @param defaultInstance optional held instance; may be {@code null}
     * @param provider       provider supplying instances on demand
     * @return the registered capability handle
     */
    public <T> Capability<T> register(Class<T> type, String name, T defaultInstance,
                             ICapabilityProvider provider) {
        return CapabilityManager.register(type, name, defaultInstance, provider);
    }

    /** Immutable snapshot of the capabilities registered so far. */
    public Collection<Capability<?>> registered() {
        return CapabilityManager.registered();
    }
}
