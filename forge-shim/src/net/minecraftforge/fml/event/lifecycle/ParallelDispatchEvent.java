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
package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Lifecycle event whose work can be queued.
 *
 * <p>On the client, {@code enqueueWork} submits the work to the vanilla client task queue
 * ({@code Minecraft.execute}/{@code tell}), which is drained on the main thread by
 * {@code runAllTasks()} each tick; the returned {@link CompletableFuture} completes (or completes
 * exceptionally) when the queued work runs. If the current thread is already the render thread
 * (the common case during {@code Minecraft.<init>} client setup), the work runs inline to avoid
 * queueing behind a snapshot that expects renderers to be present. On the dedicated server there is
 * no client task queue, so the work runs inline and the future is already completed — matching the
 * shim's single-threaded loader.</p>
 */
public class ParallelDispatchEvent extends ModLifecycleEvent {

    public ParallelDispatchEvent(ModContainer container) {
        super(container);
    }

    public CompletableFuture<Void> enqueueWork(Runnable runnable) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        enqueue(() -> {
            runnable.run();
            return null;
        }, future);
        return future;
    }

    public <T> CompletableFuture<T> enqueueWork(Supplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        enqueue(supplier, future);
        return future;
    }

    private <T> void enqueue(Supplier<T> supplier, CompletableFuture<T> future) {
        net.minecraft.client.Minecraft minecraft = clientMinecraft();
        if (minecraft == null || onRenderThread()) {
            // Dedicated server, or already on the render thread: run inline.
            try {
                future.complete(supplier.get());
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
            return;
        }
        minecraft.execute(() -> {
            try {
                future.complete(supplier.get());
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
        });
    }

    private static boolean onRenderThread() {
        return Thread.currentThread().getName().contains("Render thread");
    }

    private static net.minecraft.client.Minecraft clientMinecraft() {
        try {
            return net.minecraft.client.Minecraft.getInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
