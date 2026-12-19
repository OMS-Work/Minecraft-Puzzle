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
