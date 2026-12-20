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
package dev.architectury.registry.registries;

import dev.architectury.registry.registries.options.RegistrarOption;

/**
 * Architectury registrar builder (shape follows 13.x
 * {@code dev.architectury.registry.registries.RegistrarBuilder}).
 *
 * @param <T> registered value type
 */
public interface RegistrarBuilder<T> {

    /** Build the registrar with the options collected so far. */
    Registrar<T> build();

    /** Add a registrar option (option kinds are not bridged in this slice). */
    RegistrarBuilder<T> option(RegistrarOption option);

    /** Sync the registrar entries to connected clients (shape hook; no-op here). */
    default RegistrarBuilder<T> syncToClients() {
        return this;
    }
}
