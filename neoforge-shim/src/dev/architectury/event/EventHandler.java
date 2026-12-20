/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.architectury.event;

/**
 * Architectury event handler bootstrap.
 *
 * <p>Real Architectury's {@code EventHandler.init()} subscribes the Forge event bus and bridges
 * Forge lifecycle / player / tick / gui events into the corresponding Architectury events. In this
 * W2-2 slice that bus bridge is not wired: {@link #init()} is a deliberate no-op so mods calling it
 * do not crash. Publishing Architectury events from the Forge-family bus is a listed residual.</p>
 */
public final class EventHandler {

    private EventHandler() {
    }

    /** No-op in this slice: see class documentation. */
    public static void init() {
        // Intentionally empty: Forge-bus -> Architectury event bridge is not wired yet.
    }
}
