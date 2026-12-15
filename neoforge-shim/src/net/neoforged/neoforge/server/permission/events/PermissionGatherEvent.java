/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.server.permission.events;

import net.neoforged.bus.api.Event;

/** Permission node gather event. */
public class PermissionGatherEvent extends Event {

    public static class Nodes extends PermissionGatherEvent {
        public void addNodes(Object... nodes) {
        }
    }
}
