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

/** Minimal client setup event. */
public class FMLClientSetupEvent extends net.neoforged.bus.api.Event implements net.neoforged.fml.event.IModBusEvent {

    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
        java.util.concurrent.CompletableFuture<Void> future = new java.util.concurrent.CompletableFuture<>();
        Runnable task = () -> {
            try {
                work.run();
                future.complete(null);
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
        };
        // During Minecraft construction we are already on the render thread; executing queued work there is required because renderers are snapshotted right after client setup.
        if (Thread.currentThread().getName().contains("Render thread")) {
            task.run();
            return future;
        }
        try {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft != null) {
                minecraft.execute(task);
                return future;
            }
        } catch (Throwable ignored) {
        }
        task.run();
        return future;
    }
}
