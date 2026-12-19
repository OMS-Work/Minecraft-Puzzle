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
