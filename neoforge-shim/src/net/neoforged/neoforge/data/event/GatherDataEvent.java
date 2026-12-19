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
package net.neoforged.neoforge.data.event;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Datagen gathering event; never fired by Puzzle. */
public class GatherDataEvent extends Event implements IModBusEvent {

    public GatherDataEvent() {
    }

    public Object getGenerator() {
        return null;
    }

    public Object getLookupProvider() {
        return null;
    }

    public boolean includeClient() {
        return false;
    }

    public boolean includeServer() {
        return false;
    }

    public net.neoforged.neoforge.common.data.ExistingFileHelper getExistingFileHelper() {
        return null;
    }
}
