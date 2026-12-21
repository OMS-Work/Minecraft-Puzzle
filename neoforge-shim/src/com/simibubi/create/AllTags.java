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
package com.simibubi.create;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Minimal Create tag constants needed by Mechanicals when Create is absent. */
public final class AllTags {

    public static final class AllItemTags {
        public static final AllItemTags PACKAGES = new AllItemTags("packages");

        public final TagKey<Item> tag;

        private AllItemTags(String path) {
            this.tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("create", path));
        }
    }

    private AllTags() {
    }
}