/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import java.util.function.Consumer;

import net.neoforged.bus.api.Event;

/** Fired to let mods modify default data components of items. */
public class ModifyDefaultComponentsEvent extends Event {

    public ModifyDefaultComponentsEvent() {
    }

    public void modify(Object item, Consumer<Object> consumer) {
    }
}
