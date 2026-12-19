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
package net.neoforged.fml.event.lifecycle;

import java.util.concurrent.CompletableFuture;

import net.neoforged.bus.api.Event;

/** Fired during dedicated server setup. */
public class FMLDedicatedServerSetupEvent extends Event implements net.neoforged.fml.event.IModBusEvent {

    public FMLDedicatedServerSetupEvent() {
    }

    /** NeoForge runs queued work on the server thread before the event returns; Puzzle already dispatches on the server thread, so run inline and hand back a completed future. */
    public CompletableFuture<Void> enqueueWork(Runnable work) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        try {
            work.run();
            future.complete(null);
        } catch (Throwable failure) {
            future.completeExceptionally(failure);
        }
        return future;
    }
}
