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
package net.neoforged.neoforge.event;

import net.minecraft.server.packs.resources.PreparableReloadListener;

/** Minimal reload listener registration event. */
public class AddReloadListenerEvent extends net.neoforged.bus.api.Event {

    public void addListener(PreparableReloadListener listener) {
        net.neoforged.neoforge.client.event.ClientReloadListeners.add(null, listener);
    }

    public void addListener(String id, PreparableReloadListener listener) {
        net.neoforged.neoforge.client.event.ClientReloadListeners.add(
                id == null ? null : net.minecraft.resources.ResourceLocation.tryParse(id), listener);
    }

    public Object getServerResources() {
        return null;
    }
}
