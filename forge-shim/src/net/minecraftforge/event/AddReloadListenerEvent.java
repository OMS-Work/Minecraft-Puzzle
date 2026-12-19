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
