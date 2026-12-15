/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import com.mojang.brigadier.CommandDispatcher;
import net.neoforged.bus.api.Event;

/** Client command registration. */
public class RegisterClientCommandsEvent extends Event {

    private final CommandDispatcher<?> dispatcher;

    public RegisterClientCommandsEvent(CommandDispatcher<?> dispatcher) {
        this.dispatcher = dispatcher;
    }

    public CommandDispatcher<?> getDispatcher() {
        return dispatcher;
    }
}
