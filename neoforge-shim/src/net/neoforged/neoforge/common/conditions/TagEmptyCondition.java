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
package net.neoforged.neoforge.common.conditions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public final class TagEmptyCondition implements ICondition {
    private final TagKey<?> tag;
    private final ResourceLocation location;
    private final String namespace;
    private final String path;

    public TagEmptyCondition(ResourceLocation location) {
        this.location = location;
        this.tag = null;
        this.namespace = location.getNamespace();
        this.path = location.getPath();
    }

    public TagEmptyCondition(TagKey<?> tag) {
        this.tag = tag;
        this.location = tag.location();
        this.namespace = tag.location().getNamespace();
        this.path = tag.location().getPath();
    }

    public TagEmptyCondition(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
        this.location = ResourceLocation.tryBuild(namespace, path);
        this.tag = null;
    }

    public TagEmptyCondition(String location) {
        ResourceLocation parsed = ResourceLocation.tryParse(location);
        this.location = parsed;
        this.tag = null;
        this.namespace = parsed != null ? parsed.getNamespace() : "minecraft";
        this.path = parsed != null ? parsed.getPath() : location;
    }

    @Override
    public boolean test(IContext context) {
        // No conditional data loading is performed; treat every tag as empty.
        return true;
    }
}
