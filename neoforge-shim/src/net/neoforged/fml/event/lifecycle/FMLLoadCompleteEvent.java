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

import net.neoforged.bus.api.Event;

/** Fired when loading has completed. */
public class FMLLoadCompleteEvent extends Event implements net.neoforged.fml.event.IModBusEvent {

    public FMLLoadCompleteEvent() {
    }

    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
        net.minecraft.client.Minecraft minecraft = null;
        try {
            minecraft = net.minecraft.client.Minecraft.getInstance();
        } catch (Throwable ignored) {
        }
        if (minecraft != null) {
            return minecraft.submit(work);
        }
        work.run();
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }
}
