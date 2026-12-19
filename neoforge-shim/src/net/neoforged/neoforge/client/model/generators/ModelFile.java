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

/** Minimal datagen model reference used by NeoForge mods' data providers. */
public class ModelFile {

    private final ResourceLocation location;

    public ModelFile(ResourceLocation location) {
        this.location = location;
    }

    public ModelFile(ResourceLocation parent, ResourceLocation location) {
        this.location = location;
    }

    public ResourceLocation getLocation() {
        return location;
    }

    public static class UncheckedModelFile extends ModelFile {
        public UncheckedModelFile(ResourceLocation location) {
            super(location);
        }
    }

    public static class ExistingModelFile extends ModelFile {
        public ExistingModelFile(ResourceLocation parent, net.neoforged.neoforge.common.data.ExistingFileHelper helper) {
            super(parent, parent);
        }
    }
}
