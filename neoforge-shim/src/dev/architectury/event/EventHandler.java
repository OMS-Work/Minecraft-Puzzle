/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
