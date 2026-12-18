/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.client.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Client resource reload listener registration event (1.21.1 shape).
 *
 * <p>Listeners are registered through the Puzzle NeoForge shim
 * {@code net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent}, which the
 * existing {@code ReloadManagerCompat} hook attaches to the client-side resource manager. The Forge
 * event itself is not posted to a Forge bus yet, so this class is a shape stub pending a client
 * reload-listener registration driver.</p>
 */
public class RegisterClientReloadListenersEvent extends Event implements IModBusEvent {

    private final net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent delegate =
            new net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent();

    /** Registers the given reload listener to the client-side resource manager. */
    public void registerReloadListener(PreparableReloadListener reloadListener) {
        delegate.registerReloadListener(reloadListener);
    }

    /** Registers a named reload listener to the client-side resource manager. */
    public void registerListener(ResourceLocation id, PreparableReloadListener reloadListener) {
        delegate.registerListener(id, reloadListener);
    }
}
