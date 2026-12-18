/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.eventbus.api.GenericEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shape stub of Forge's {@code AttachCapabilitiesEvent<T>}.
 *
 * <p>Fired in real Forge when an entity, block entity, item or level is created, so mods can attach
 * capability providers. This lane does not patch any object-creation path to post the event, and
 * the registered providers are not dispatched to a backing store (see the
 * {@link ICapabilityProvider} stub note). NeoForge's attachment-data compat
 * ({@code AttachmentInterfaceCompat} / {@code CapabilityExtensionCompat} /
 * {@code ItemStackCapabilityCompat}) serves the NeoForge attachment API, which is structurally
 * different from Forge's capability-provider registry; a thin bridge is not attempted here.</p>
 */
public class AttachCapabilitiesEvent<T> extends GenericEvent<T> {

    private final T obj;
    private final Map<ResourceLocation, ICapabilityProvider> caps = new LinkedHashMap<>();
    private final Map<ResourceLocation, ICapabilityProvider> view = Collections.unmodifiableMap(caps);
    private final List<Runnable> listeners = new ArrayList<>();
    private final List<Runnable> listenersView = Collections.unmodifiableList(listeners);

    public AttachCapabilitiesEvent(Class<T> type, T obj) {
        super(type);
        this.obj = obj;
    }

    /** The object being created; little state is set on it at this point. */
    public T getObject() {
        return obj;
    }

    /**
     * Attach a capability provider. Keys must be unique; the domain is conventionally the mod id.
     */
    public void addCapability(ResourceLocation key, ICapabilityProvider cap) {
        if (caps.containsKey(key)) {
            throw new IllegalStateException("Duplicate Capability Key: " + key + " " + cap);
        }
        caps.put(key, cap);
    }

    /** Unmodifiable view of the capabilities attached to this object. */
    public Map<ResourceLocation, ICapabilityProvider> getCapabilities() {
        return view;
    }

    /** Register a callback fired when the attached object is invalidated (entity/TE removal). */
    public void addListener(Runnable listener) {
        this.listeners.add(listener);
    }

    public List<Runnable> getListeners() {
        return listenersView;
    }
}
