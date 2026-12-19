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
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.resources.ResourceLocation;

/** Minimal model builder surface referenced by datagen providers. */
public class ModelBuilder extends ModelFile {

    public ModelBuilder(ResourceLocation parent, ResourceLocation location) {
        super(parent, location);
    }

    public ModelBuilder parent(ResourceLocation parent) {
        return this;
    }

    public ModelBuilder texture(String key, ResourceLocation texture) {
        return this;
    }

    public ModelBuilder texture(String key, String texture) {
        return this;
    }

    public ModelBuilder element() {
        return this;
    }

    public ModelBuilder text(String key) {
        return this;
    }

    public ModelBuilder loader(ResourceLocation loader) {
        return this;
    }
}
