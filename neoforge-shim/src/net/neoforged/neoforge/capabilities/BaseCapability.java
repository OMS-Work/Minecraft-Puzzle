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

    /** NeoForge 21.1.x accessor. */
    public Class<C> contextClass() {
        return contextType;
    }
}
