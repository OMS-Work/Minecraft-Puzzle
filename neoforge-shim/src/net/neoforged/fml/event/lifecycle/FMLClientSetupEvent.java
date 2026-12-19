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
