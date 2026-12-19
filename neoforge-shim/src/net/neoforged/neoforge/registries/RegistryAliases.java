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
package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceLocation;

/** NeoForge's {@code Registry#addAlias} hook; aliases are bookkeeping only in Puzzle. */
public final class RegistryAliases {

    private RegistryAliases() {
    }

    public static void addAlias(Object registry, ResourceLocation from, ResourceLocation to) {
        System.out.println("[Puzzle] registry alias " + from + " -> " + to);
    }
}
