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
package net.neoforged.neoforge.client.gui;

/** Identifiers of vanilla GUI layers. */
public final class VanillaGuiLayers {

    public static final net.minecraft.resources.ResourceLocation HOTBAR =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("hotbar");
    public static final net.minecraft.resources.ResourceLocation EXPERIENCE_BAR =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("experience_bar");
    public static final net.minecraft.resources.ResourceLocation CROSSHAIR =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("crosshair");
    public static final net.minecraft.resources.ResourceLocation PLAYER_HEALTH =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("player_health");
    public static final net.minecraft.resources.ResourceLocation CAMERA_OVERLAYS =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("neoforge", "camera_overlays");
    public static final net.minecraft.resources.ResourceLocation AIR_LEVEL =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("air_level");
    public static final net.minecraft.resources.ResourceLocation FOOD_LEVEL =
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("food_level");

    private VanillaGuiLayers() {
    }
}
