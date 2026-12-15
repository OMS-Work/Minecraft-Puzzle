/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.neoforged.bus.api.Event;

/** Fired to let mods register game test classes. */
public class RegisterGameTestsEvent extends Event {

    public RegisterGameTestsEvent() {
    }

    public void register(Class<?> testClass) {
    }
}
