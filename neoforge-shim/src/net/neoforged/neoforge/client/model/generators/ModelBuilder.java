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
