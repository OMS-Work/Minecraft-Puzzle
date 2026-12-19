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
package net.neoforged.neoforge.capabilities;

/** Built-in capability tokens. */
public final class Capabilities {

    private Capabilities() {
    }

    public static final class FluidHandler {
        public static final ItemCapability<Object, Void> ITEM = new ItemCapability<>();
        public static final BlockCapability<Object, Void> BLOCK = new BlockCapability<>();
        public static final Object ENTITY = null;
    }

    public static final class EnergyStorage {
        public static final BlockCapability<Object, Void> BLOCK = new BlockCapability<>();
        public static final ItemCapability<Object, Void> ITEM = new ItemCapability<>();
        public static final Object ENTITY = null;
    }

    public static final class ItemHandler {
        public static final ItemCapability<Object, Void> ITEM = new ItemCapability<>();
        public static final BlockCapability<Object, Void> BLOCK = new BlockCapability<>();
        public static final EntityCapability<Object, Void> ENTITY = new EntityCapability<>();
    }
}
