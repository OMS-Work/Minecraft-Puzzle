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

import net.minecraft.resources.ResourceLocation;

public class BaseCapability<T, C> {

    private final ResourceLocation name;
    private final Class<T> type;
    private final Class<C> contextType;

    protected BaseCapability(ResourceLocation name, Class<T> type, Class<C> contextType) {
        this.name = name;
        this.type = type;
        this.contextType = contextType;
    }

    public ResourceLocation name() {
        return name;
    }

    public Class<T> type() {
        return type;
    }

    /** NeoForge 1.21.x accessor used by capability providers. */
    public Class<T> typeClass() {
        return type;
    }

    public Class<C> contextType() {
        return contextType;
    }
}
