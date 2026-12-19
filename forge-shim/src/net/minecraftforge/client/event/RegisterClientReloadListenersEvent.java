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
