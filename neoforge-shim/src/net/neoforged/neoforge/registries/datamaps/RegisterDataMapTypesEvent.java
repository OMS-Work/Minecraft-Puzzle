/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.datamaps;

import net.neoforged.bus.api.Event;

/** Data map type registration event. */
public class RegisterDataMapTypesEvent extends Event {

    public void register(DataMapType<?, ?> type) {
    }
}
