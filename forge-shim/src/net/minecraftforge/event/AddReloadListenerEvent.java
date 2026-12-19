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
package net.minecraftforge.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.impl.ForgeReloadListeners;

/**
 * Forge 1.21.1 server data-pack reload listener registration event, posted to each Forge mod
 * bus during the FML lifecycle window (after {@code FMLCommonSetupEvent}).
 *
 * <p>Listeners registered here are installed on the dedicated server's
 * {@code ReloadableServerResources} resource manager by {@link ForgeReloadListeners} and run on
 * every server resource reload (the initial startup reload included). This is the server-side
 * counterpart of {@code RegisterClientReloadListenersEvent} (client resources).</p>
 */
public class AddReloadListenerEvent extends Event implements IModBusEvent {

    /** Registers a server data-pack reload listener without an explicit id. */
    public void addListener(PreparableReloadListener listener) {
        ForgeReloadListeners.add(null, listener);
    }

    /** Registers a named server data-pack reload listener. */
    public void addListener(ResourceLocation id, PreparableReloadListener listener) {
        ForgeReloadListeners.add(id, listener);
    }
}
