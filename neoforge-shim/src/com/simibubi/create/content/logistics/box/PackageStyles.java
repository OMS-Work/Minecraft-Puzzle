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
package com.simibubi.create.content.logistics.box;

/** Minimal Create package style holder for Mechanicals' optional package item. */
public final class PackageStyles {

    public static final class PackageStyle {
        public final String name;
        public final int width;
        public final int height;
        public final float rarity;
        public final boolean canBeRare;

        public PackageStyle(String name, int width, int height, float rarity, boolean canBeRare) {
            this.name = name;
            this.width = width;
            this.height = height;
            this.rarity = rarity;
            this.canBeRare = canBeRare;
        }
    }

    private PackageStyles() {
    }
}