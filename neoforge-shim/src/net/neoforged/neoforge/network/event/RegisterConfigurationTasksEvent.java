/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.network.event;

import net.neoforged.bus.api.Event;

/** Fired during configuration to register configuration tasks. */
public class RegisterConfigurationTasksEvent extends Event {

    public RegisterConfigurationTasksEvent() {
    }

    public void register(Object... tasks) {
    }
}
