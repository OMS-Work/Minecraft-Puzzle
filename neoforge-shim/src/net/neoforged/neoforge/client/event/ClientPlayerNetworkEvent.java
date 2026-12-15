/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;

/** Client player network events. */
public class ClientPlayerNetworkEvent extends Event {

    public static class LoggingIn extends ClientPlayerNetworkEvent {
    }

    public static class LoggingOut extends ClientPlayerNetworkEvent {
    }

    public static class Clone extends ClientPlayerNetworkEvent {
    }
}
