/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.minecraft.server.packs.resources.PreparableReloadListener;

/** Minimal reload listener registration event. */
public class AddReloadListenerEvent extends net.neoforged.bus.api.Event {

    public void addListener(PreparableReloadListener listener) {
        net.neoforged.neoforge.client.event.ClientReloadListeners.add(null, listener);
    }

    public void addListener(String id, PreparableReloadListener listener) {
        net.neoforged.neoforge.client.event.ClientReloadListeners.add(
                id == null ? null : net.minecraft.resources.ResourceLocation.tryParse(id), listener);
    }

    public Object getServerResources() {
        return null;
    }
}
