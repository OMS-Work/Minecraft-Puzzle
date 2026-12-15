/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;

/** Fired during dedicated server setup. */
public class FMLDedicatedServerSetupEvent extends Event implements net.neoforged.fml.event.IModBusEvent {

    public FMLDedicatedServerSetupEvent() {
    }
}
