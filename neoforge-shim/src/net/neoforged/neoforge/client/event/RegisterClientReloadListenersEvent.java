/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Client reload-listener registration event. */
public class RegisterClientReloadListenersEvent extends Event implements IModBusEvent {

    public void registerReloadListener(PreparableReloadListener listener) {
        if (listener != null) {
            ClientReloadListeners.add(null, listener);
        }
    }

    public void registerListener(ResourceLocation id, PreparableReloadListener listener) {
        ClientReloadListeners.add(id, listener);
    }
}
