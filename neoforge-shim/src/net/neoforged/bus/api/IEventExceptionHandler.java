/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.bus.api;

/** NeoForge event-bus exception handler (used by KotlinForForge's mod bus builder). */
public interface IEventExceptionHandler {
    void handleException(IEventBus bus, Event event, EventListener[] listeners, int index, Throwable throwable);
}
