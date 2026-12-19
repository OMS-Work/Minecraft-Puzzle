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

import net.minecraft.core.RegistryAccess;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired after a tag reload so mods can react to (or force) a data reload.
 *
 * <p>Forge fires it from {@code ReloadableServerResources.updateRegistryTags}; Puzzle hooks the
 * same method. When the registry access cannot be recovered {@link #getRegistryAccess()} may be
 * {@code null} — callers should null-check it.</p>
 */
public class TagsUpdatedEvent extends Event {

    private final RegistryAccess registryAccess;
    private final UpdateCause updateCause;
    private final boolean integratedServer;

    public TagsUpdatedEvent(RegistryAccess registryAccess, boolean fromClientPacket,
                            boolean isIntegratedServerConnection) {
        this.registryAccess = registryAccess;
        this.updateCause = fromClientPacket ? UpdateCause.CLIENT_DATA_LOAD : UpdateCause.SERVER_DATA_LOAD;
        this.integratedServer = isIntegratedServerConnection;
    }

    public RegistryAccess getRegistryAccess() {
        return registryAccess;
    }

    public UpdateCause getUpdateCause() {
        return updateCause;
    }

    public boolean shouldUpdateStaticData() {
        return updateCause != UpdateCause.CLIENT_DATA_LOAD;
    }

    /** {@code true} when the tag update happened on an integrated (singleplayer/LAN) server. */
    public boolean isIntegratedServer() {
        return integratedServer;
    }

    public enum UpdateCause {
        SERVER_DATA_LOAD,
        CLIENT_DATA_LOAD
    }
}
