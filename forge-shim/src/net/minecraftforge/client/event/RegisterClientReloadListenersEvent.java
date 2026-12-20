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
package net.minecraftforge.client.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Client resource reload listener registration event (1.21.1 shape).
 *
 * <p>Listeners are registered through the Puzzle NeoForge shim
 * {@code net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent}, which the
 * existing {@code ReloadManagerCompat} hook attaches to the client-side resource manager. The event
 * is posted to each Forge mod bus from the client setup window in
 * {@code ForgeLifecycleDriver.postClientSetup()}.</p>
 */
public class RegisterClientReloadListenersEvent extends Event implements IModBusEvent {

    private final net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent delegate =
            new net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent();

    /** Registers the given reload listener to the client-side resource manager. */
    public void registerReloadListener(PreparableReloadListener reloadListener) {
        delegate.registerReloadListener(reloadListener);
    }

    /** Registers a named reload listener to the client-side resource manager. */
    public void registerListener(ResourceLocation id, PreparableReloadListener reloadListener) {
        delegate.registerListener(id, reloadListener);
    }
}
