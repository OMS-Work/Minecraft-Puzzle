/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
