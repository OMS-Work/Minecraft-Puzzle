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
